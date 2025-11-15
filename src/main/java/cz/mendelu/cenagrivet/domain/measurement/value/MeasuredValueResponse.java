package cz.mendelu.cenagrivet.domain.measurement.value;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MeasuredValueResponse {
    private Long id;
    private Integer orderIndex;
    private String name;
    private String type;

    private Double numberValue;
    private String textValue;
    private Boolean boolValue;
    private Long dateValue;
    private String fileUrl;

    public MeasuredValueResponse(MeasurementValue v) {
        this.id = v.getId();
        this.orderIndex = v.getOrderIndex();
        this.name = v.getName();
        this.type = v.getType();
        this.numberValue = v.getNumberValue();
        this.textValue = v.getTextValue();
        this.boolValue = v.getBoolValue();
        this.dateValue = v.getDateValue();
        this.fileUrl = v.getFileUrl();
    }
}