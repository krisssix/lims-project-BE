package cz.mendelu.cenagrivet.domain.measurement.stats;

import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import lombok.Data;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/measurement-stats")
@CrossOrigin(origins="http://localhost:3000")
public class StatsController {

    private final StatsService stats;

    public StatsController(StatsService stats) {
        this.stats = stats;
    }

    @PostMapping("/compute")
    public ObjectResponse<Map<String,Double>> compute(@RequestBody StatsRequest req) {
        // Zatím vstup už obsahuje čísla (frontend může připravit).
        List<Double> values = req.getValues();
        Map<String,Double> result = Map.of(
                "mean", stats.mean(values),
                "median", stats.median(values),
                "stdDev", stats.stdDev(values),
                "min", stats.min(values),
                "max", stats.max(values),
                "count", (double) stats.count(values)
        );
        return ObjectResponse.of(result, r -> r);
    }

    @Data
    public static class StatsRequest {
        private List<Double> values;
    }
}