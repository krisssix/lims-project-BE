package cz.mendelu.cenagrivet.domain.measurement. value;

import lombok.Data;

@Data
public class MeasuredValueRequest {
    private Integer orderIndex;
    private Integer recordIndex;
    private Integer blockIndex;
    private String name;
    private String type;

    private Double numberValue;
    private String textValue;
    private Boolean boolValue;
    private Long dateValue;
    private String fileUrl;
}