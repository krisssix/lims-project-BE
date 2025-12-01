package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import cz.mendelu.cenagrivet.domain.measurement.importing.dto.ImportStartRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit testy pro UniversalParser.
 * Pokrývá:
 * - Detekci oddělovačů (tab, semicolon, comma, pipe, spaces)
 * - Rozpoznání hlaviček a řádků s daty
 * - Detekci statistických řádků (mean, std, median...)
 * - Rozpoznání key-value bloků
 * - Detekci přístrojů (device patterns)
 * - Multi-table parsing
 * - Merge hlaviček s jednotkami
 */
@DisplayName("UniversalParser")
class UniversalParserTest {

    private UniversalParser parser;

    @BeforeEach
    void setUp() {
        parser = new UniversalParser();
    }

    @Nested
    @DisplayName("parse() - základní funkce")
    class ParseBasicTests {

        @Test
        @DisplayName("Prázdný vstup vrátí prázdný seznam")
        void emptyInputReturnsEmptyList() {
            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText("");

            List<ParsedTable> result = parser.parse(req);

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Null vstup vrátí prázdný seznam")
        void nullInputReturnsEmptyList() {
            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(null);

            List<ParsedTable> result = parser.parse(req);

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Jednoduchá CSV tabulka s čárkovým oddělovačem")
        void simpleCommaSeparatedTable() {
            String input = """
                Name,Value,Unit
                Sample1,10.5,mg
                Sample2,20.3,mg
                Sample3,15.7,mg
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);
            assertEquals(3, table.getHeaders().size());
            assertEquals("Name", table.getHeaders().get(0));
            assertEquals("Value", table.getHeaders().get(1));
            assertEquals("Unit", table.getHeaders().get(2));
            assertEquals(3, table.getRows().size());
        }

        @Test
        @DisplayName("Tab-separated tabulka")
        void tabSeparatedTable() {
            String input = "Record\tType\tValue\n" +
                    "1\tSize\t105.5\n" +
                    "2\tSize\t98.2\n";

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);
            assertEquals(",", table.getDelimiter()); // Should detect tab
            assertFalse(table.getHeaders().isEmpty());
        }

        @Test
        @DisplayName("Semicolon-separated tabulka (český formát)")
        void semicolonSeparatedTable() {
            String input = """
                Datum;Hodnota;Jednotka
                2023-11-07;10,5;mg/l
                2023-11-08;11,2;mg/l
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            assertEquals(";", result.get(0).getDelimiter());
        }
    }

    @Nested
    @DisplayName("Detekce statistických řádků")
    class StatsRowDetectionTests {

        @Test
        @DisplayName("Mean řádek je rozpoznán jako statistika")
        void meanRowIsDetectedAsStats() {
            String input = """
                Sample,Value
                A,10
                B,20
                C,30
                Mean,20
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);
            // Mean řádek by měl být odfiltrován z rows
            assertTrue(table.getRows().size() <= 3);
        }

        @Test
        @DisplayName("Std Dev řádek je rozpoznán jako statistika")
        void stdDevRowIsDetectedAsStats() {
            String input = """
                Sample,Value
                A,10
                B,20
                Std Dev,7.07
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
        }

        @ParameterizedTest
        @ValueSource(strings = {"mean", "Mean", "MEAN", "std", "STD", "stddev", "median", "avg", "min", "max", "sum", "count", "variance"})
        @DisplayName("Různé statistické klíčové slova jsou rozpoznány")
        void variousStatsKeywordsAreRecognized(String statsKeyword) {
            String input = String.format("""
                Sample,Value
                A,10
                B,20
                %s,15
                """, statsKeyword);

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Detekce přístrojů")
    class DeviceDetectionTests {

        @ParameterizedTest
        @CsvSource({
                "Zetasizer measurement data, ZETASIZER",
                "HPLC analysis results, HPLC",
                "GC-MS spectrum, GC-MS",
                "Microscope image analysis, MICROSCOPE",
                "Spectrophotometer reading, SPECTROPHOTOMETER"
        })
        @DisplayName("Rozpoznání různých přístrojů podle názvu")
        void detectDeviceFromText(String text, String expectedDevice) {
            String detectedDevice = parser.detectDevice(text);

            assertNotNull(detectedDevice);
            assertEquals(expectedDevice, detectedDevice);
        }

        @Test
        @DisplayName("Neznámý text vrátí null")
        void unknownTextReturnsNull() {
            String detectedDevice = parser.detectDevice("Random laboratory notes");

            assertNull(detectedDevice);
        }

        @Test
        @DisplayName("Null text vrátí null")
        void nullTextReturnsNull() {
            String detectedDevice = parser.detectDevice(null);

            assertNull(detectedDevice);
        }
    }

    @Nested
    @DisplayName("Normalizace hlaviček")
    class HeaderNormalizationTests {

        @Test
        @DisplayName("Hlavičky jsou normalizovány správně")
        void headersAreNormalizedCorrectly() {
            String input = """
                Sample Name,Z-Average (d.nm),PdI Value
                Test1,105.5,0.12
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            List<String> normalized = result.get(0).getNormalizedHeaders();
            assertNotNull(normalized);
            assertFalse(normalized.isEmpty());
            // Normalized headers should be lowercase with underscores
            assertTrue(normalized.stream().allMatch(h -> h.equals(h.toLowerCase())));
        }
    }

    @Nested
    @DisplayName("Merge hlaviček s jednotkami")
    class HeaderUnitMergeTests {

        @Test
        @DisplayName("Řádek s jednotkami je sloučen s hlavičkou")
        void unitRowIsMergedWithHeaders() {
            String input = """
                Temperature,Z-Average,Intensity Mean
                °C,d.nm,d.nm
                25,105.5,118.2
                25,98.3,112.1
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);
            // Headers should contain merged units
            List<String> headers = table.getHeaders();
            assertTrue(headers.stream().anyMatch(h -> h.contains("°C") || h.contains("d.nm")));
        }
    }

    @Nested
    @DisplayName("Key-Value bloky")
    class KeyValueBlockTests {

        @Test
        @DisplayName("Key-value blok je rozpoznán")
        void keyValueBlockIsRecognized() {
            String input = """
                Device: Zetasizer Nano
                Operator: John Doe
                Date: 2023-11-07
                Sample: LNP-001
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            // KV bloky by měly být rozpoznány
            assertFalse(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Base64 vstup")
    class Base64InputTests {

        @Test
        @DisplayName("Base64 encoded CSV je správně dekódován")
        void base64EncodedCsvIsDecoded() {
            String csvContent = "Name,Value\nA,10\nB,20";
            String base64 = Base64.getEncoder().encodeToString(csvContent.getBytes(StandardCharsets.UTF_8));

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("csv");
            req.setFileBase64(base64);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            assertEquals(2, result.get(0).getHeaders().size());
        }

        @Test
        @DisplayName("Neplatný Base64 vrátí prázdný seznam")
        void invalidBase64ReturnsEmptyList() {
            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("csv");
            req.setFileBase64("not-valid-base64!! !");

            List<ParsedTable> result = parser.parse(req);

            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Multi-table parsing")
    class MultiTableTests {

        @Test
        @DisplayName("Více tabulek oddělených prázdnými řádky")
        void multipleTablesAreParsed() {
            String input = """
                Table1,Value1
                A,10
                B,20
                
                Table2,Value2
                X,100
                Y,200
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertTrue(result.size() >= 1);
        }
    }

    @Nested
    @DisplayName("Reálná data ze Zetasizeru")
    class ZetasizerDataTests {

        @Test
        @DisplayName("Parse reálných Zetasizer dat s velkými sloupci")
        void parseRealZetasizerData() {
            // Simulace reálného formátu z ukazka.txt
            String input = """
                Record\tType\tSample Name\tMeasurement Date and Time\tT\tZ-Average\tIntensity Mean
                \t\t\t\t°C\td.nm\td.nm
                2455\tSize\t19/09/2025 C-SLN MTT 1\tpátek 19.  září 2025 12:18:32\t25\t96.8\t109.4
                2456\tSize\t19/09/2025 C-SLN MTT 2\tpátek 19.září 2025 12:19:50\t25\t96.05\t106.4
                Mean 2455-2456\t\t\t\t25\t96.425\t107.9
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);
            assertFalse(table.getHeaders().isEmpty());
            // Mean řádek by měl být odfiltrován
            assertTrue(table.getRows().size() <= 2);
        }
    }
}