package cz.mendelu.cenagrivet.domain.measurement.value;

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

    @Deprecated
    private String fileUrl; // Deprecated - use fileId instead

    private Long fileId; // New: reference to file_object
}