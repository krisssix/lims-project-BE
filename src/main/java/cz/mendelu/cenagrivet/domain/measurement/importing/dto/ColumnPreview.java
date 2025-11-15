package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;

@Data
public class ColumnPreview {
    private Integer index;
    private String header;
    private String normalized;
    private String inferredType; // 'float' | 'int' | 'bool' | 'date' | 'text' | 'file'
    private Integer nonEmptyCount;
    private Integer distinctCount;
}