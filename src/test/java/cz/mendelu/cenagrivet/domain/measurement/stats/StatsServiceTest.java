package cz.mendelu.cenagrivet.domain.measurement.stats;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatsServiceTest {

    private final StatsService service = new StatsService();

    @Test
    @DisplayName("Mean of empty list returns NaN")
    void meanEmpty() {
        assertTrue(Double.isNaN(service.mean(List.of())));
    }

    @Test
    @DisplayName("Mean, min, max, count for simple positive set")
    void basicAggregates() {
        var data = List.of(1.0, 2.0, 3.0, 4.0);
        assertEquals(2.5, service.mean(data), 1e-9);
        assertEquals(1.0, service.min(data), 1e-9);
        assertEquals(4.0, service.max(data), 1e-9);
        assertEquals(4, service.count(data));
    }

    @Test
    @DisplayName("Median odd count")
    void medianOdd() {
        var data = List.of(9.0, 1.0, 5.0); // sorted -> 1,5,9
        assertEquals(5.0, service.median(data), 1e-9);
    }

    @Test
    @DisplayName("Median even count")
    void medianEven() {
        var data = List.of(10.0, 2.0, 4.0, 8.0); // sorted -> 2,4,8,10 median (4+8)/2
        assertEquals(6.0, service.median(data), 1e-9);
    }

    @Test
    @DisplayName("Median empty returns NaN")
    void medianEmpty() {
        assertTrue(Double.isNaN(service.median(List.of())));
    }

    @Test
    @DisplayName("StdDev single element = 0")
    void stdDevSingle() {
        assertEquals(0.0, service.stdDev(List.of(42.0)), 1e-9);
    }

    @Test
    @DisplayName("StdDev sample calculation (unbiased n-1)")
    void stdDevSample() {
        // Data: 2,4,4,4,5,5,7,9 ; Known sample std dev = 2.138089935299395
        var data = List.of(2.0,4.0,4.0,4.0,5.0,5.0,7.0,9.0);
        assertEquals(2.1380899353, service.stdDev(data), 1e-9);
    }

    @Test
    @DisplayName("Handles negatives and duplicates")
    void negativesAndDuplicates() {
        var data = List.of(-5.0, -5.0, 0.0, 10.0);
        assertEquals(-5.0, service.min(data), 1e-9);
        assertEquals(10.0, service.max(data), 1e-9);
        assertEquals(4, service.count(data));
        assertEquals(-2.5, service.median(data), 1e-9);
    }

    @Test
    @DisplayName("Precision tolerance for floating calculations")
    void precisionTolerance() {
        var data = List.of(0.1, 0.2, 0.3);
        assertEquals(0.2, service.mean(data), 1e-12);
        assertEquals(0.2, service.median(data), 1e-12);
    }
}
