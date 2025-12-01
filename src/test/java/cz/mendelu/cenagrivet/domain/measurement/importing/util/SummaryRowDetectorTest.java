package cz. mendelu.cenagrivet.domain. measurement.importing.util;

import org. junit.jupiter.api.DisplayName;
import org.junit. jupiter.api. Nested;
import org.junit.jupiter. api.Test;
import org.junit. jupiter.params. ParameterizedTest;
import org.junit.jupiter.params. provider.NullAndEmptySource;
import org. junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit testy pro SummaryRowDetector.
 * Detekce statistických/summary řádků v importovaných datech.
 */
@DisplayName("SummaryRowDetector")
class SummaryRowDetectorTest {

    @Nested
    @DisplayName("isSummary() - detekce statistických řádků")
    class IsSummaryTests {

        @ParameterizedTest
        @ValueSource(strings = {
                "mean",
                "Mean",
                "MEAN",
                "Mean 2455-2471",
                "mean value"
        })
        @DisplayName("Mean řádky jsou rozpoznány jako summary")
        void meanRowsAreDetected(String firstCell) {
            assertTrue(SummaryRowDetector.isSummary(firstCell));
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "std",
                "Std",
                "STD",
                "Std Dev",
                "std dev",
                "stddev"
        })
        @DisplayName("Std řádky jsou rozpoznány jako summary")
        void stdRowsAreDetected(String firstCell) {
            assertTrue(SummaryRowDetector.isSummary(firstCell));
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "avg",
                "Avg",
                "AVG",
                "Average",
                "avg value"
        })
        @DisplayName("Average řádky jsou rozpoznány jako summary")
        void avgRowsAreDetected(String firstCell) {
            assertTrue(SummaryRowDetector.isSummary(firstCell));
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "median",
                "Median",
                "MEDIAN",
                "median value"
        })
        @DisplayName("Median řádky jsou rozpoznány jako summary")
        void medianRowsAreDetected(String firstCell) {
            assertTrue(SummaryRowDetector.isSummary(firstCell));
        }
    }

    @Nested
    @DisplayName("isSummary() - negativní případy")
    class NotSummaryTests {

        @ParameterizedTest
        @NullAndEmptySource
        @DisplayName("Null a prázdný string nejsou summary")
        void nullAndEmptyAreNotSummary(String firstCell) {
            assertFalse(SummaryRowDetector.isSummary(firstCell));
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "Sample1",
                "2455",
                "Test measurement",
                "meandering path",  // contains "mean" but not at start
                "data",
                "Value"
        })
        @DisplayName("Běžné hodnoty nejsou rozpoznány jako summary")
        void regularValuesAreNotSummary(String firstCell) {
            assertFalse(SummaryRowDetector.isSummary(firstCell));
        }

        @Test
        @DisplayName("Whitespace-only string není summary")
        void whitespaceOnlyIsNotSummary() {
            assertFalse(SummaryRowDetector. isSummary("   "));
        }
    }

    @Nested
    @DisplayName("isSummary() - edge cases")
    class EdgeCaseTests {

        @Test
        @DisplayName("Mean s mezerou na začátku je rozpoznán")
        void meanWithLeadingSpaceIsDetected() {
            assertTrue(SummaryRowDetector.isSummary("  mean"));
        }

        @Test
        @DisplayName("Mean s mezerou na konci je rozpoznán")
        void meanWithTrailingSpaceIsDetected() {
            assertTrue(SummaryRowDetector.isSummary("mean  "));
        }

        @Test
        @DisplayName("Číslo následované mean není summary")
        void numberFollowedByMeanIsNotSummary() {
            assertFalse(SummaryRowDetector.isSummary("123mean"));
        }
    }
}