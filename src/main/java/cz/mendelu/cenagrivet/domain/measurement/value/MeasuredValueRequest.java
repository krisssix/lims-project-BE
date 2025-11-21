package cz.mendelu.cenagrivet.domain.measurement.value;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** DTO used when creating/updating a measurement with multiple values */
@Data
public class MeasuredValueRequest {
    @NotNull
    private Integer orderIndex;

    @NotEmpty
    private String name;
    @NotEmpty
    private String type;

    private Integer recordIndex;
    private Double numberValue;
    private String textValue;
    private Boolean boolValue;
    private Long dateValue;
    private String fileUrl;
}