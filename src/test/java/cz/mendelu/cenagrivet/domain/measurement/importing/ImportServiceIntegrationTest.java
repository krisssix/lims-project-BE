package cz.mendelu.cenagrivet.domain.measurement.importing;

import cz.mendelu.cenagrivet.domain.measurement.importing.dto.ImportStartRequest;
import cz.mendelu.cenagrivet.domain.measurement.importing.parser.ParsedTable;
import cz.mendelu.cenagrivet.domain.measurement.importing.parser.UniversalParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Import Service Integration Tests")
class ImportServiceIntegrationTest {

    private UniversalParser parser;

    @BeforeEach
    void setUp() {
        parser = new UniversalParser();
    }

    @Nested
    @DisplayName("Zetasizer Data Format")
    class ZetasizerDataTests {

        @Test
        @DisplayName("Parse Zetasizer export s hlavičkami a jednotkami, odfiltrovat Mean/Std Dev")
        void parseZetasizerWithHeadersAndUnits() {
            String zetasizerData = """
                Record\tType\tSample Name\tMeasurement Date and Time\tT\tZ-Average\tIntensity Mean\tVolume Mean\tNumber Mean\tPdI
                \t\t\t\t°C\td.nm\td.nm\td.nm\td.nm\t
                2455\tSize\tC-SLN MTT 1\t19/09/2025 12:18:32\t25\t96.8\t109.4\t85.14\t63.25\t0.105
                2456\tSize\tC-SLN MTT 2\t19/09/2025 12:19:50\t25\t96.05\t106.4\t84.52\t64.98\t0.124
                2457\tSize\tC-SLN MTT 3\t19/09/2025 12:21:08\t25\t95.2\t107.2\t84.04\t63.52\t0.127
                Mean 2455-2457\t\t\t\t25\t96.02\t107.67\t84.57\t63.92\t0.119
                Std Dev\t\t\t\t0\t0.8\t1.51\t0.55\t0.9\t0.012
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(zetasizerData);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);

            // Headers exist and unit line merged only when units are detected
            assertFalse(table.getHeaders().isEmpty());
            assertTrue(table.getHeaders().size() >= 9);

            // Mean/Std Dev rows should be filtered from data
            assertTrue(table.getRows().size() <= 3);

            // Normalized headers available
            assertNotNull(table.getNormalizedHeaders());
            assertFalse(table.getNormalizedHeaders().isEmpty());

            // First header should be "Record" unchanged
            assertEquals("Record", table.getHeaders().get(0));
        }

        @Test
        @DisplayName("Detekce Mean a Std Dev řádků (odfiltrovat)")
        void detectMeanAndStdDevRows() {
            String data = """
                Sample,Value
                A,10
                B,20
                C,30
                Mean,20
                Std Dev,8.16
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(data);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);

            // Only A,B,C must remain
            assertEquals(3, table.getRows().size());
            List<String> firstCells = table.getRows().stream().map(r -> r.isEmpty() ? "" : r.get(0).toLowerCase()).toList();
            assertTrue(firstCells.contains("a"));
            assertTrue(firstCells.contains("b"));
            assertTrue(firstCells.contains("c"));
        }
    }

    @Nested
    @DisplayName("Multi-block Data")
    class MultiBlockTests {

        @Test
        @DisplayName("Parse data s KV blokem a tabulkami, oddělené prázdnými řádky")
        void parseMultiTableData() {
            String multiTableData = """
                Device: Zetasizer Nano ZS
                Operator: Lab Tech
                Date: 2023-11-07

                Record,Type,Value
                1,Size,105.5
                2,Size,98.3
                3,Size,102.1

                X Intensity,Record 3
                0.4,0
                0.463,0
                0.536,0
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(multiTableData);

            List<ParsedTable> result = parser.parse(req);

            // Parser may return multiple blocks; at least one table with headers must be present
            assertFalse(result.isEmpty());
            assertTrue(result.stream().anyMatch(t -> !t.getHeaders().isEmpty()));
        }

        @Test
        @DisplayName("Parse key-value metadata bloku samotného")
        void parseKeyValueMetadataOnly() {
            String kvData = """
                Device: Spectrophotometer
                Model: UV-2600
                Serial: ABC123
                Calibration Date: 2023-10-15
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(kvData);

            List<ParsedTable> result = parser.parse(req);

            // Could be recognized as a KV block parsed into a table-like structure or metadata-only block
            assertFalse(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Delimiter Detection")
    class DelimiterDetectionTests {

        @Test
        @DisplayName("Auto-detect tab delimiter")
        void autoDetectTabDelimiter() {
            String tabData = "A\tB\tC\n1\t2\t3\n4\t5\t6";

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(tabData);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            assertEquals(3, result.get(0).getHeaders().size());
            assertEquals("\t", result.get(0).getDelimiter());
        }

        @Test
        @DisplayName("Auto-detect semicolon delimiter (EU formát)")
        void autoDetectSemicolonDelimiter() {
            String semiData = "A;B;C\n1;2;3\n4;5;6";

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(semiData);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            assertEquals(";", result.get(0).getDelimiter());
            assertEquals(3, result.get(0).getHeaders().size());
        }

        @Test
        @DisplayName("Explicitní delimiter přes request")
        void useExplicitDelimiter() {
            String data = "A|B|C\n1|2|3";

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(data);
            req.setDelimiter("|");

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            assertEquals("|", result.get(0).getDelimiter());
        }
    }

    @Nested
    @DisplayName("Base64 Import")
    class Base64ImportTests {

        @Test
        @DisplayName("Import CSV z Base64 stringu")
        void importCsvFromBase64() {
            String csvContent = """
                Sample,Temperature,pH,Conductivity
                S001,25.5,7.2,1250
                S002,26.1,7.0,1180
                S003,25.8,7.1,1220
                """;
            String base64 = Base64.getEncoder().encodeToString(csvContent.getBytes(StandardCharsets.UTF_8));

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("csv");
            req.setFileBase64(base64);

            List<ParsedTable> result = parser.parse(req);

            assertFalse(result.isEmpty());
            ParsedTable table = result.get(0);
            assertEquals(4, table.getHeaders().size());
            assertEquals("Sample", table.getHeaders().get(0));
            assertEquals("Conductivity", table.getHeaders().get(3));
            assertTrue(table.getRows().size() >= 3);
        }

        @Test
        @DisplayName("Neplatný Base64 vrátí prázdný seznam")
        void invalidBase64ReturnsEmptyList() {
            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("csv");
            req.setFileBase64("not-valid-base64!!");

            List<ParsedTable> result = parser.parse(req);

            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("Prázdný text a null")
        void emptyAndNull() {
            ImportStartRequest req1 = new ImportStartRequest();
            req1.setSourceType("text");
            req1.setRawText("");
            List<ParsedTable> r1 = parser.parse(req1);
            assertTrue(r1.isEmpty());

            ImportStartRequest req2 = new ImportStartRequest();
            req2.setSourceType("text");
            req2.setRawText(null);
            List<ParsedTable> r2 = parser.parse(req2);
            assertTrue(r2.isEmpty());
        }

        @Test
        @DisplayName("Nečekané whitespace, smíšené oddělovače")
        void weirdWhitespaceAndMixedDelimiters() {
            String input = " Name , Value , Unit \n  Sample1 , 10.5 , mg \n\tSample2\t,\t20.3\t,\tmg";

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);
            assertFalse(result.isEmpty());
            ParsedTable t = result.get(0);
            assertEquals("Name", t.getHeaders().get(0).trim());
            assertEquals(2, t.getRows().size());
        }

        @Test
        @DisplayName("Hlavičky se shodnou s jednotkami pouze když řádek vypadá jako jednotky")
        void mergeUnitsOnlyWhenUnits() {
            String input = """
                Name,Value,Unit
                Sample1,10.5,mg
                Sample2,20.3,mg
                """;

            ImportStartRequest req = new ImportStartRequest();
            req.setSourceType("text");
            req.setRawText(input);

            List<ParsedTable> result = parser.parse(req);

            ParsedTable table = result.get(0);
            // Ensure header didn't become "Name (Sample1)"
            assertEquals("Name", table.getHeaders().get(0));
        }
    }
}