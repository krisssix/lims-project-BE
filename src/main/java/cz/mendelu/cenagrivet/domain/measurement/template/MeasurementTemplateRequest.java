package cz.mendelu.cenagrivet.domain.measurement.template;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class MeasurementTemplateRequest {
    @NotEmpty
    private String name;

    // Preferujeme deviceCode kvůli FE (M1/M2...), ale můžete poslat i deviceId
    private String deviceCode;
    private Long deviceId;

    @NotNull
    private List<TemplateFieldRequest> fields;
}