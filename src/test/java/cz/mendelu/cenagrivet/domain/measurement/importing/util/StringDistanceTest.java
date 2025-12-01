package cz.mendelu. cenagrivet. domain.measurement.importing.util;

import org.junit.jupiter.api.DisplayName;
import org. junit.jupiter.api.Nested;
import org.junit. jupiter.api.Test;
import org. junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter. params.provider.CsvSource;

import static org.junit.jupiter.api. Assertions.*;

/**
 * Unit testy pro StringDistance.
 * Testuje Levenshteinovu vzdálenost pro fuzzy matching.
 */
@DisplayName("StringDistance")
class StringDistanceTest {

    @Nested
    @DisplayName("levenshtein() - základní případy")
    class BasicLevenshteinTests {

        @Test
        @DisplayName("Identické řetězce mají vzdálenost 0")
        void identicalStringsHaveZeroDistance() {
            assertEquals(0, StringDistance.levenshtein("test", "test"));
            assertEquals(0, StringDistance.levenshtein("", ""));
            assertEquals(0, StringDistance.levenshtein("Sample Name", "Sample Name"));
        }

        @Test
        @DisplayName("Prázdný řetězec vs neprázdný")
        void emptyVsNonEmpty() {
            assertEquals(4, StringDistance.levenshtein("", "test"));
            assertEquals(4, StringDistance. levenshtein("test", ""));
        }

        @Test
        @DisplayName("Null je zpracován jako prázdný řetězec")
        void nullTreatedAsEmpty() {
            assertEquals(0, StringDistance.levenshtein(null, null));
            assertEquals(0, StringDistance.levenshtein(null, ""));
            assertEquals(0, StringDistance. levenshtein("", null));
            assertEquals(4, StringDistance.levenshtein(null, "test"));
            assertEquals(4, StringDistance.levenshtein("test", null));
        }
    }

    @Nested
    @DisplayName("levenshtein() - operace")
    class LevenshteinOperationsTests {

        @ParameterizedTest
        @CsvSource({
                "kitten, sitten, 1",  // substituce k->s
                "sitten, sittin, 1",  // substituce e->i
                "sittin, sitting, 1", // vložení g
                "test, tests, 1",     // vložení s
                "tests, test, 1",     // smazání s
                "abc, ab, 1",         // smazání c
                "ab, abc, 1",         // vložení c
                "a, b, 1",            // substituce
                "abc, xyz, 3",        // 3 substituce
                "kitten, sitting, 3"  // klasický příklad
        })
        @DisplayName("Správná vzdálenost pro různé operace")
        void correctDistanceForOperations(String a, String b, int expectedDistance) {
            assertEquals(expectedDistance, StringDistance.levenshtein(a, b));
        }

        @Test
        @DisplayName("Vzdálenost je symetrická")
        void distanceIsSymmetric() {
            assertEquals(
                    StringDistance.levenshtein("kitten", "sitting"),
                    StringDistance.levenshtein("sitting", "kitten")
            );
            assertEquals(
                    StringDistance.levenshtein("abc", "xyz"),
                    StringDistance.levenshtein("xyz", "abc")
            );
        }
    }

    @Nested
    @DisplayName("levenshtein() - praktické případy")
    class PracticalCasesTests {

        @Test
        @DisplayName("Podobné názvy hlaviček")
        void similarHeaderNames() {
            // Typické překlepy nebo variace
            assertTrue(StringDistance.levenshtein("Temperature", "Temperatur") <= 2);
            assertTrue(StringDistance.levenshtein("Z-Average", "ZAverage") <= 2);
            assertTrue(StringDistance.levenshtein("Sample Name", "SampleName") <= 2);
        }

        @Test
        @DisplayName("Case-insensitive podobnost (vyžaduje předzpracování)")
        void caseInsensitiveSimilarity() {
            String a = "temperature". toLowerCase();
            String b = "Temperature".toLowerCase();
            assertEquals(0, StringDistance.levenshtein(a, b));
        }

        @Test
        @DisplayName("Vzdálenost pro fuzzy matching hlaviček")
        void fuzzyMatchingHeaders() {
            // Pro fuzzy matching: vzdálenost <= 2 = match
            int threshold = 2;

            assertTrue(StringDistance.levenshtein("PdI", "PDI") <= threshold);
            assertTrue(StringDistance.levenshtein("Z-Average", "Z Average") <= threshold);
            assertFalse(StringDistance.levenshtein("Temperature", "Intensity") <= threshold);
        }
    }

    @Nested
    @DisplayName("levenshtein() - edge cases")
    class EdgeCasesTests {

        @Test
        @DisplayName("Jednoznakové řetězce")
        void singleCharStrings() {
            assertEquals(0, StringDistance.levenshtein("a", "a"));
            assertEquals(1, StringDistance.levenshtein("a", "b"));
            assertEquals(1, StringDistance.levenshtein("a", ""));
        }

        @Test
        @DisplayName("Dlouhé řetězce")
        void longStrings() {
            String a = "a". repeat(100);
            String b = "a".repeat(100);
            assertEquals(0, StringDistance. levenshtein(a, b));

            String c = "a".repeat(99) + "b";
            assertEquals(1, StringDistance.levenshtein(a, c));
        }

        @Test
        @DisplayName("Unicode znaky")
        void unicodeCharacters() {
            assertEquals(0, StringDistance.levenshtein("°C", "°C"));
            assertEquals(1, StringDistance. levenshtein("°C", "°F"));
            assertEquals(1, StringDistance. levenshtein("µg", "mg"));
        }
    }
}