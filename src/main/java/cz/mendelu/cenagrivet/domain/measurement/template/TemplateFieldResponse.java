package cz.mendelu.cenagrivet.domain.measurement.template;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TemplateFieldResponse {
    private Long id;
    private Integer orderIndex;
    private String type;
    private Boolean required;
    private String name;

    public TemplateFieldResponse(MeasurementTemplateField f) {
        this.id = f.getId();
        this.orderIndex = f.getOrderIndex();
        this.type = f.getType();
        this.required = f.getRequired();
        this.name = f.getName();
    }
}