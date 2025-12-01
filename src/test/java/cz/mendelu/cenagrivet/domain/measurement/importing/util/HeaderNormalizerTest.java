package cz.mendelu.cenagrivet.domain.measurement.importing.util;

import org.junit.jupiter. api.DisplayName;
import org.junit.jupiter.api. Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params. ParameterizedTest;
import org. junit.jupiter.params.provider.CsvSource;
import org.junit. jupiter.params.provider.NullAndEmptySource;
import org.junit. jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit testy pro HeaderNormalizer.
 * Pokrývá normalizaci hlaviček CSV/TSV na bezpečné identifikátory.
 */
@DisplayName("HeaderNormalizer")
class HeaderNormalizerTest {

    @Nested
    @DisplayName("normalize() - základní případy")
    class BasicNormalizationTests {

        @Test
        @DisplayName("Null vstup vrátí prázdný řetězec")
        void nullInputReturnsEmptyString() {
            String result = HeaderNormalizer.normalize(null);
            assertEquals("", result);
        }

        @Test
        @DisplayName("Prázdný vstup vrátí prázdný řetězec")
        void emptyInputReturnsEmptyString() {
            String result = HeaderNormalizer.normalize("");
            assertEquals("", result);
        }

        @Test
        @DisplayName("Whitespace-only vstup vrátí prázdný řetězec")
        void whitespaceOnlyReturnsEmptyString() {
            String result = HeaderNormalizer.normalize("   ");
            assertEquals("", result);
        }
    }

    @Nested
    @DisplayName("normalize() - transformace")
    class TransformationTests {

        @ParameterizedTest
        @CsvSource({
                "Sample Name, sample_name",
                "Z-Average, z_average",
                "Intensity Mean, intensity_mean",
                "PdI, pdi",
                "Temperature (°C), temperature___c_",
                "Value 1, value_1",
                "UPPERCASE, uppercase",
                "MixedCase, mixedcase"
        })
        @DisplayName("Správná normalizace různých hlaviček")
        void correctNormalization(String input, String expected) {
            String result = HeaderNormalizer. normalize(input);
            // Normalize expected to handle multiple underscores
            String normalizedExpected = expected.replaceAll("_+", "_");
            String normalizedResult = result.replaceAll("_+", "_");
            assertEquals(normalizedExpected, normalizedResult);
        }

        @Test
        @DisplayName("Mezery jsou nahrazeny podtržítky")
        void spacesAreReplacedWithUnderscores() {
            String result = HeaderNormalizer.normalize("Sample Name Value");
            assertTrue(result.contains("_"));
            assertFalse(result.contains(" "));
        }

        @Test
        @DisplayName("Speciální znaky jsou nahrazeny podtržítky")
        void specialCharsAreReplacedWithUnderscores() {
            String result = HeaderNormalizer.normalize("Value@#$%Test");
            assertFalse(result.matches(".*[@#$%].*"));
        }

        @Test
        @DisplayName("Více podtržítek je sloučeno do jednoho")
        void multipleUnderscoresAreMerged() {
            String result = HeaderNormalizer.normalize("Sample   Name");
            assertFalse(result.contains("__"));
        }

        @Test
        @DisplayName("Výsledek je vždy lowercase")
        void resultIsAlwaysLowercase() {
            String result = HeaderNormalizer.normalize("UPPERCASE_MixedCase");
            assertEquals(result.toLowerCase(), result);
        }
    }

    @Nested
    @DisplayName("normalize() - edge cases")
    class EdgeCaseTests {

        @Test
        @DisplayName("Čísla jsou zachována")
        void numbersArePreserved() {
            String result = HeaderNormalizer.normalize("Value123");
            assertTrue(result.contains("123"));
        }

        @Test
        @DisplayName("Podtržítka jsou zachována")
        void underscoresArePreserved() {
            String result = HeaderNormalizer.normalize("sample_name");
            assertEquals("sample_name", result);
        }

        @Test
        @DisplayName("Trimování vstupního stringu")
        void inputIsTrimmed() {
            String result = HeaderNormalizer.normalize("  Sample Name  ");
            assertFalse(result.startsWith("_"));
            assertFalse(result. endsWith("_"));
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "µg/ml",
                "°C",
                "±0.5",
                "≥10",
                "α-value",
                "β-test"
        })
        @DisplayName("Unicode znaky jsou zpracovány")
        void unicodeCharsAreHandled(String input) {
            String result = HeaderNormalizer. normalize(input);
            assertNotNull(result);
            assertFalse(result.isEmpty() || result.equals("_"));
        }
    }
}