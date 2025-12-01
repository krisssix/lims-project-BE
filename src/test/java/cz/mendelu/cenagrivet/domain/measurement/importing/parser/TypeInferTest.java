package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit testy pro TypeInfer.
 * Pokrývá inference typů sloupců z vzorků dat.
 */
@DisplayName("TypeInfer")
class TypeInferTest {

    @Nested
    @DisplayName("looksInt() - detekce celých čísel")
    class LooksIntTests {

        @ParameterizedTest
        @ValueSource(strings = {"0", "1", "123", "-1", "-999", "+42", "999999"})
        @DisplayName("Platná celá čísla jsou rozpoznána")
        void validIntegersAreRecognized(String value) {
            assertTrue(TypeInfer.looksInt(value));
        }

        @ParameterizedTest
        @ValueSource(strings = {"1.5", "3.14", "-1.0", "1,5", "abc", "", "1.0"})
        @DisplayName("Neplatné hodnoty nejsou rozpoznány jako int")
        void invalidValuesAreNotInt(String value) {
            assertFalse(TypeInfer.looksInt(value));
        }

        @Test
        @DisplayName("Null není int")
        void nullIsNotInt() {
            assertFalse(TypeInfer.looksInt(null));
        }
    }

    @Nested
    @DisplayName("looksFloat() - detekce desetinných čísel")
    class LooksFloatTests {

        @ParameterizedTest
        @ValueSource(strings = {"1.5", "3.14", "-1.0", "0.5", ".5", "1.", "1,5", "-3,14"})
        @DisplayName("Platná desetinná čísla jsou rozpoznána")
        void validFloatsAreRecognized(String value) {
            assertTrue(TypeInfer.looksFloat(value));
        }

        @ParameterizedTest
        @ValueSource(strings = {"123", "-1", "abc", ""})
        @DisplayName("Celá čísla a neplatné ho  dnoty nejsou float")
        void integersAndInvalidAreNotFloat(String value) {
            assertFalse(TypeInfer.looksFloat(value));
        }

        @Test
        @DisplayName("Null není float")
        void nullIsNotFloat() {
            assertFalse(TypeInfer.looksFloat(null));
        }
    }

    @Nested
    @DisplayName("looksBool() - detekce boolean hodnot")
    class LooksBoolTests {

        @ParameterizedTest
        @ValueSource(strings = {"true", "True", "TRUE", "false", "False", "FALSE", "1", "0", "yes", "no", "y", "n", "ano", "ne", "t", "f"})
        @DisplayName("Platné boolean hodnoty jsou rozpoznány")
        void validBooleansAreRecognized(String value) {
            assertTrue(TypeInfer.looksBool(value));
        }

        @ParameterizedTest
        @ValueSource(strings = {"maybe", "123", "1.5", "abc", ""})
        @DisplayName("Neplatné hodnoty nejsou boolean")
        void invalidValuesAreNotBool(String value) {
            assertFalse(TypeInfer.looksBool(value));
        }

        @Test
        @DisplayName("Null není boolean")
        void nullIsNotBool() {
            assertFalse(TypeInfer.looksBool(null));
        }
    }

    @Nested
    @DisplayName("looksDate() - detekce dat")
    class LooksDateTests {

        @ParameterizedTest
        @ValueSource(strings = {
                "2023-11-07",
                "2023-11-07 14:30",
                "2023-11-07 14:30:00",
                "2023-11-07T14:30:00",
                "7.11.2023",
                "07.11.2023",
                "7.11.  2023"
        })
        @DisplayName("Platná data jsou rozpoznána")
        void validDatesAreRecognized(String value) {
            assertTrue(TypeInfer.looksDate(value));
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "123", "1.5", ""})
        @DisplayName("Neplatné hodnoty nejsou datum")
        void invalidValuesAreNotDate(String value) {
            assertFalse(TypeInfer.looksDate(value));
        }

        @Test
        @DisplayName("Null není datum")
        void nullIsNotDate() {
            assertFalse(TypeInfer.looksDate(null));
        }
    }

    @Nested
    @DisplayName("looksFile() - detekce souborů")
    class LooksFileTests {

        @ParameterizedTest
        @ValueSource(strings = {
                "image.png",
                "photo.jpg",
                "document.pdf",
                "data.csv",
                "report.xlsx",
                "https://example.com/file.png",
                "s3://bucket/file.pdf",
                "file:///path/to/file.txt"
        })
        @DisplayName("Platné soubory/URL jsou rozpoznány")
        void validFilesAreRecognized(String value) {
            assertTrue(TypeInfer.looksFile(value));
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "123", "file", "image", ""})
        @DisplayName("Neplatné hodnoty nejsou soubor")
        void invalidValuesAreNotFile(String value) {
            assertFalse(TypeInfer.looksFile(value));
        }

        @Test
        @DisplayName("Null není soubor")
        void nullIsNotFile() {
            assertFalse(TypeInfer.looksFile(null));
        }
    }

    @Nested
    @DisplayName("inferForColumn() - inference typu sloupce")
    class InferForColumnTests {

        @Test
        @DisplayName("Sloupec s celými čísly je INT")
        void intColumnIsDetected() {
            String[] samples = {"1", "2", "3", "4", "5"};
            assertEquals(ColumnType.INT, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Sloupec s desetinnými čísly je FLOAT")
        void floatColumnIsDetected() {
            String[] samples = {"1.5", "2.3", "3.14", "4.0", "5.5"};
            assertEquals(ColumnType.FLOAT, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Smíšený sloupec int/float je FLOAT")
        void mixedIntFloatIsFloat() {
            String[] samples = {"1", "2.5", "3", "4.0", "5"};
            assertEquals(ColumnType.FLOAT, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Sloupec s boolean hodnotami je BOOL")
        void boolColumnIsDetected() {
            String[] samples = {"true", "false", "true", "true", "false"};
            assertEquals(ColumnType.BOOL, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Sloupec s daty je DATE")
        void dateColumnIsDetected() {
            String[] samples = {"2023-01-01", "2023-02-15", "2023-03-20"};
            assertEquals(ColumnType.DATE, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Sloupec se soubory je FILE")
        void fileColumnIsDetected() {
            String[] samples = {"image1.png", "image2.jpg", "doc.pdf"};
            assertEquals(ColumnType.FILE, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Smíšený sloupec s textem je TEXT")
        void mixedTextColumnIsText() {
            String[] samples = {"Sample A", "Sample B", "Sample C"};
            assertEquals(ColumnType.TEXT, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Prázdný sloupec je TEXT")
        void emptyColumnIsText() {
            String[] samples = {};
            assertEquals(ColumnType.TEXT, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Sloupec s null hodnotami je TEXT")
        void nullValuesColumnIsText() {
            String[] samples = {null, null, null};
            assertEquals(ColumnType.TEXT, TypeInfer.inferForColumn(samples));
        }

        @Test
        @DisplayName("Sloupec s převážně prázdnými hodnotami a čísly je FLOAT/INT")
        void mostlyEmptyWithNumbersIsNumeric() {
            String[] samples = {"", "", "1.5", "", "2.5", ""};
            ColumnType result = TypeInfer.inferForColumn(samples);
            assertTrue(result == ColumnType.FLOAT || result == ColumnType.INT);
        }

        @Test
        @DisplayName("60% práh pro typ je respektován")
        void thresholdIsRespected() {
            // 4 z 5 = 80% čísel -> mělo by být FLOAT
            String[] samples = {"1.5", "2.5", "3.5", "4.5", "text"};
            assertEquals(ColumnType.FLOAT, TypeInfer.inferForColumn(samples));

            // 2 z 5 = 40% čísel -> mělo by být TEXT (pod prahem 60%)
            String[] samples2 = {"1.5", "2.5", "text", "text", "text"};
            assertEquals(ColumnType.TEXT, TypeInfer.inferForColumn(samples2));
        }
    }
}