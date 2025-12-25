package cz.mendelu.cenagrivet.domain.measurement.series;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MeasurementSeriesRequest {
    private String seriesType;
    private String seriesName;
    private String seriesScope; // "record" or "summary"
    private Integer linkedRecordIndex;
    private String linkedRecordDescription;

    @JsonProperty("xValues")
    private List<Double> xValues;

    @JsonProperty("yValues")
    private List<Double> yValues;

    private String xUnit;
    private String yUnit;
}