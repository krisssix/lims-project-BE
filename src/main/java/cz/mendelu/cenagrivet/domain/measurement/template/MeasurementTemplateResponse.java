package cz.mendelu.cenagrivet.domain.measurement.template;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class MeasurementTemplateResponse {
    private Long id;
    private String name;

    private Long deviceId;
    private String deviceCode;
    private String deviceName;
    private String deviceColor;

    private Long projectId;

    private List<TemplateFieldResponse> fields;

    public MeasurementTemplateResponse(MeasurementTemplate t) {
        this.id = t.getId();
        this.name = t.getName();
        this.deviceId = t.getDevice().getId();
        this.deviceCode = t.getDevice().getCode();
        this.deviceName = t.getDevice().getName();
        this.deviceColor = t.getDevice().getColor();
        this.projectId = t.getProject().getId();
        this.fields = t.getFields().stream().map(TemplateFieldResponse::new).toList();
    }
}