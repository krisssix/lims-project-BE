package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class ImportPreviewResponse {
    private Long sessionId;
    private List<String> rawHeaders;
    private List<String> normalizedHeaders;
    private List<Map<String,String>> sampleRows;
    private Long suggestedTemplateId;
    private Map<String,String> suggestedMapping;
    private List<Integer> summaryRowIndexes;
    private String state;

    // NEW: plný seznam rozpoznaných tabulek (zpětná kompatibilita zachována)
    private List<TablePreview> tables;
}