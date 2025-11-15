package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class TablePreview {
    private String tableName;
    private Integer headerRowIndex;
    private List<String> rawHeaders;
    private List<String> normalizedHeaders;
    private List<ColumnPreview> columns;
    private List<Map<String,String>> sampleRows;
}