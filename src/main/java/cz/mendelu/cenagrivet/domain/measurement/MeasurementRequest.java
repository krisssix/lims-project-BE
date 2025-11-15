package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.measurement.value.MeasuredValueRequest;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MeasurementRequest {
    @NotNull private Double value;
    @NotNull private String type;
    @NotNull private String unit;
    @NotNull private Long timestamp;

    private Long boardCardId;

    private Long templateId;      // optional
    private String groupId;       // optional
    private String note;          // optional

    private String measuredByUsername;

    private List<MeasuredValueRequest> values;
}