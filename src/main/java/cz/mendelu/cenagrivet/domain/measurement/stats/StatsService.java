package cz.mendelu.cenagrivet.domain.measurement.stats;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class StatsService {

    public double mean(List<Double> xs) {
        return xs.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
    }

    public double median(List<Double> xs) {
        if (xs.isEmpty()) return Double.NaN;
        var sorted = xs.stream().sorted().toList();
        int n = sorted.size();
        return (n % 2 == 1) ? sorted.get(n/2) : (sorted.get(n/2 - 1) + sorted.get(n/2)) / 2.0;
    }

    public double stdDev(List<Double> xs) {
        if (xs.size() <= 1) return 0;
        double m = mean(xs);
        double variance = xs.stream().mapToDouble(v -> (v - m)*(v - m)).sum() / (xs.size() - 1);
        return Math.sqrt(variance);
    }

    public double min(List<Double> xs) {
        return xs.stream().mapToDouble(Double::doubleValue).min().orElse(Double.NaN);
    }

    public double max(List<Double> xs) {
        return xs.stream().mapToDouble(Double::doubleValue).max().orElse(Double.NaN);
    }

    public long count(List<Double> xs) {
        return xs.size();
    }
}