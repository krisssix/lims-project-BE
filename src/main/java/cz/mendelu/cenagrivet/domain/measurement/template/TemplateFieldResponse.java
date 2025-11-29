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
    private Long blockId;
    private Integer blockIndex;
    private String blockTitle;

    public TemplateFieldResponse(MeasurementTemplateField f) {
        this.id = f.getId();
        this.orderIndex = f.getOrderIndex();
        this.type = f.getType();
        this.required = f.getRequired();
        this.name = f.getName();
        this.blockId = f.getBlock() != null ? f.getBlock().getId() : null;
        this.blockIndex = f.getBlock() != null ? f.getBlock().getBlockIndex() : null;
        this.blockTitle = f.getBlock() != null ? f.getBlock().getTitle() : null;
    }
}
