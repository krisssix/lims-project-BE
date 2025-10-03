package cz.mendelu.cenagrivet.domain.measurement;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * PATCH payload for updating an existing measurement.
 * All fields are optional; only provided fields are updated.
 * If 'values' are provided, they replace the existing collection (orphanRemoval=true).
 */
@Data
public class MeasurementUpdateRequest {
    private Double value;
    private String type;
    private String unit;
    private Long timestamp;

    private List<MeasuredValueRequest> values;
}