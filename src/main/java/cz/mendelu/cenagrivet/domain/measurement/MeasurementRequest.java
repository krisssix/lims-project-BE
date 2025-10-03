package cz.mendelu.cenagrivet.domain.measurement;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MeasurementRequest {
    @NotNull
    private Double value;   // keep – we’ll fill with first numeric for legacy/sorting
    @NotNull
    private String type;
    @NotNull
    private String unit;
    @NotNull
    private Long timestamp;

    private Long boardCardId;

    // NEW
    private List<MeasuredValueRequest> values;
}