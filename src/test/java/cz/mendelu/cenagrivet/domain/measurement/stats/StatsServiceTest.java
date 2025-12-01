package cz.mendelu.cenagrivet.domain.measurement.stats;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit testy pro StatsService.
 * Pokrývá výpočet základních statistických ukazatelů.
 */
@DisplayName("StatsService")
class StatsServiceTest {

    private StatsService statsService;

    @BeforeEach
    void setUp() {
        statsService = new StatsService();
    }

    @Nested
    @DisplayName("mean() - průměr")
    class MeanTests {

        @Test
        @DisplayName("Průměr jednoduchého seznamu")
        void simpleMean() {
            List<Double> values = Arrays.asList(1.0, 2.0, 3.0, 4.0, 5.0);
            assertEquals(3.0, statsService.mean(values), 0.0001);
        }

        @Test
        @DisplayName("Průměr jedné hodnoty")
        void singleValueMean() {
            List<Double> values = Collections.singletonList(10.0);
            assertEquals(10.0, statsService.mean(values), 0.0001);
        }

        @Test
        @DisplayName("Průměr prázdného seznamu je NaN")
        void emptyListMeanIsNaN() {
            List<Double> values = Collections.emptyList();
            assertTrue(Double.isNaN(statsService.mean(values)));
        }

        @Test
        @DisplayName("Průměr záporných hodnot")
        void negativeMean() {
            List<Double> values = Arrays.asList(-5.0, -10.0, -15.0);
            assertEquals(-10.0, statsService.mean(values), 0.0001);
        }

        @Test
        @DisplayName("Průměr smíšených hodnot")
        void mixedMean() {
            List<Double> values = Arrays.asList(-10.0, 0.0, 10.0);
            assertEquals(0.0, statsService.mean(values), 0.0001);
        }
    }

    @Nested
    @DisplayName("median() - medián")
    class MedianTests {

        @Test
        @DisplayName("Medián lichého počtu hodnot")
        void oddCountMedian() {
            List<Double> values = Arrays.asList(1.0, 3.0, 5.0, 7.0, 9.0);
            assertEquals(5.0, statsService.median(values), 0.0001);
        }

        @Test
        @DisplayName("Medián sudého počtu hodnot")
        void evenCountMedian() {
            List<Double> values = Arrays.asList(1.0, 2.0, 3.0, 4.0);
            assertEquals(2.5, statsService.median(values), 0.0001);
        }

        @Test
        @DisplayName("Medián jedné hodnoty")
        void singleValueMedian() {
            List<Double> values = Collections.singletonList(10.0);
            assertEquals(10.0, statsService.median(values), 0.0001);
        }

        @Test
        @DisplayName("Medián prázdného seznamu je NaN")
        void emptyListMedianIsNaN() {
            List<Double> values = Collections.emptyList();
            assertTrue(Double.isNaN(statsService.median(values)));
        }

        @Test
        @DisplayName("Medián neseřazených hodnot")
        void unsortedMedian() {
            List<Double> values = Arrays.asList(9.0, 1.0, 5.0, 3.0, 7.0);
            assertEquals(5.0, statsService.median(values), 0.0001);
        }
    }

    @Nested
    @DisplayName("stdDev() - směrodatná odchylka")
    class StdDevTests {

        @Test
        @DisplayName("Směrodatná odchylka jednoduchého seznamu")
        void simpleStdDev() {
            List<Double> values = Arrays.asList(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0);
            // Sample std dev = sqrt(32/7) ≈ 2.138
            assertEquals(2.138, statsService.stdDev(values), 0.01);
        }

        @Test
        @DisplayName("Směrodatná odchylka stejných hodnot je 0")
        void identicalValuesStdDevIsZero() {
            List<Double> values = Arrays.asList(5.0, 5.0, 5.0, 5.0);
            assertEquals(0.0, statsService.stdDev(values), 0.0001);
        }

        @Test
        @DisplayName("Směrodatná odchylka jedné hodnoty je 0")
        void singleValueStdDevIsZero() {
            List<Double> values = Collections.singletonList(10.0);
            assertEquals(0.0, statsService.stdDev(values), 0.0001);
        }

        @Test
        @DisplayName("Směrodatná odchylka prázdného seznamu je 0")
        void emptyListStdDevIsZero() {
            List<Double> values = Collections.emptyList();
            assertEquals(0.0, statsService.stdDev(values), 0.0001);
        }

        @Test
        @DisplayName("Směrodatná odchylka dvou hodnot")
        void twoValuesStdDev() {
            List<Double> values = Arrays.asList(0.0, 10.0);
            // Sample std dev = sqrt((25+25)/1) = sqrt(50) ≈ 7.07
            assertEquals(7.07, statsService.stdDev(values), 0.01);
        }
    }

    @Nested
    @DisplayName("min() - minimum")
    class MinTests {

        @Test
        @DisplayName("Minimum jednoduchého seznamu")
        void simpleMin() {
            List<Double> values = Arrays.asList(3.0, 1.0, 4.0, 1.0, 5.0);
            assertEquals(1.0, statsService.min(values), 0.0001);
        }

        @Test
        @DisplayName("Minimum jedné hodnoty")
        void singleValueMin() {
            List<Double> values = Collections.singletonList(10.0);
            assertEquals(10.0, statsService.min(values), 0.0001);
        }

        @Test
        @DisplayName("Minimum prázdného seznamu je NaN")
        void emptyListMinIsNaN() {
            List<Double> values = Collections.emptyList();
            assertTrue(Double.isNaN(statsService.min(values)));
        }

        @Test
        @DisplayName("Minimum záporných hodnot")
        void negativeMin() {
            List<Double> values = Arrays.asList(-5.0, -10.0, -3.0);
            assertEquals(-10.0, statsService.min(values), 0.0001);
        }
    }

    @Nested
    @DisplayName("max() - maximum")
    class MaxTests {

        @Test
        @DisplayName("Maximum jednoduchého seznamu")
        void simpleMax() {
            List<Double> values = Arrays.asList(3.0, 1.0, 4.0, 1.0, 5.0);
            assertEquals(5.0, statsService.max(values), 0.0001);
        }

        @Test
        @DisplayName("Maximum jedné hodnoty")
        void singleValueMax() {
            List<Double> values = Collections.singletonList(10.0);
            assertEquals(10.0, statsService.max(values), 0.0001);
        }

        @Test
        @DisplayName("Maximum prázdného seznamu je NaN")
        void emptyListMaxIsNaN() {
            List<Double> values = Collections.emptyList();
            assertTrue(Double.isNaN(statsService.max(values)));
        }

        @Test
        @DisplayName("Maximum záporných hodnot")
        void negativeMax() {
            List<Double> values = Arrays.asList(-5.0, -10.0, -3.0);
            assertEquals(-3.0, statsService.max(values), 0.0001);
        }
    }

    @Nested
    @DisplayName("count() - počet")
    class CountTests {

        @Test
        @DisplayName("Počet jednoduchého seznamu")
        void simpleCount() {
            List<Double> values = Arrays.asList(1.0, 2.0, 3.0, 4.0, 5.0);
            assertEquals(5, statsService.count(values));
        }

        @Test
        @DisplayName("Počet prázdného seznamu je 0")
        void emptyListCountIsZero() {
            List<Double> values = Collections.emptyList();
            assertEquals(0, statsService.count(values));
        }

        @Test
        @DisplayName("Počet jedné hodnoty")
        void singleValueCount() {
            List<Double> values = Collections.singletonList(10.0);
            assertEquals(1, statsService.count(values));
        }
    }

    @Nested
    @DisplayName("Integrační testy - reálná data")
    class IntegrationTests {

        @Test
        @DisplayName("Statistiky pro reálná Zetasizer data (Z-Average)")
        void zetasizerZAverageStats() {
            // Z-Average hodnoty z ukázky dat
            List<Double> zAverage = Arrays.asList(
                    96.8, 96.05, 95.2, 96.02, 57.8, 58.09, 57.48,
                    111.0, 109.8, 108.7, 109.9, 86.01, 85.43, 84.85
            );

            double mean = statsService.mean(zAverage);
            double median = statsService.median(zAverage);
            double stdDev = statsService.stdDev(zAverage);
            double min = statsService.min(zAverage);
            double max = statsService.max(zAverage);
            long count = statsService.count(zAverage);

            assertEquals(14, count);
            assertTrue(mean > 80 && mean < 100);
            assertTrue(median > 80 && median < 100);
            assertTrue(stdDev > 0);
            assertEquals(57.48, min, 0.01);
            assertEquals(111.0, max, 0.01);
        }

        @Test
        @DisplayName("Statistiky pro PdI hodnoty")
        void pdiStats() {
            // PdI hodnoty z ukázky dat
            List<Double> pdi = Arrays.asList(
                    0.105, 0.124, 0.127, 0.118, 0.219, 0.221, 0.22,
                    0.121, 0.121, 0.149, 0.13, 0.157, 0.159, 0.166
            );

            double mean = statsService.mean(pdi);
            double stdDev = statsService.stdDev(pdi);

            assertEquals(14, statsService.count(pdi));
            assertTrue(mean > 0.1 && mean < 0.2);
            assertTrue(stdDev > 0);
        }
    }
}