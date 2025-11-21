package cz.mendelu.cenagrivet.domain.measurement.value;

import lombok.Data;

/**
 * DTO pro přenos hodnoty směrem ven (GET detail měření).
 * Přidáno pole recordIndex.
 */
@Data
public class MeasuredValueResponse {
    private Long id;
    private Integer orderIndex;
    private Integer recordIndex;
    private String name;
    private String type;

    private Double numberValue;
    private String textValue;
    private Boolean boolValue;
    private Long dateValue;
    private String fileUrl;

    public MeasuredValueResponse(MeasurementValue mv) {
        this.id = mv.getId();
        this.orderIndex = mv.getOrderIndex();
        this.recordIndex = mv.getRecordIndex();
        this.name = mv.getName();
        this.type = mv.getType();
        this.numberValue = mv.getNumberValue();
        this.textValue = mv.getTextValue();
        this.boolValue = mv.getBoolValue();
        this.dateValue = mv.getDateValue();
        this.fileUrl = mv.getFileUrl();
    }
}