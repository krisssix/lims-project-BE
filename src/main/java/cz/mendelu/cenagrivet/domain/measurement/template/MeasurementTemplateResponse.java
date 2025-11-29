package cz.mendelu.cenagrivet.domain.measurement. template;

import lombok.Data;

import java.util.List;
import java.util. stream.Collectors;

@Data
public class MeasurementTemplateResponse {
    private Long id;
    private String name;
    private Long projectId;
    private Long deviceId;
    private String deviceCode;
    private String deviceName;
    private String deviceColor;
    private List<TemplateFieldResponse> fields;
    private List<TemplateBlockResponse> blocks;

    public MeasurementTemplateResponse(MeasurementTemplate t) {
        this.id = t. getId();
        this.name = t. getName();
        this.projectId = t.getProject().getId();
        this. deviceId = t. getDevice().getId();
        this.deviceCode = t.getDevice().getCode();
        this.deviceName = t.getDevice().getName();
        this.deviceColor = t.getDevice().getColor();

        this.fields = t. getFields().stream()
                .map(TemplateFieldResponse::new)
                . collect(Collectors. toList());

        this.blocks = t.getBlocks(). stream()
                . map(TemplateBlockResponse::new)
                .collect(Collectors.toList());
    }
}