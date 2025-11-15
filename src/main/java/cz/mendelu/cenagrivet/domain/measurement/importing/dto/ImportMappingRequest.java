package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;
import java.util.Map;
import java.util.List;

@Data
public class ImportMappingRequest {
    private Map<String,String> mapping; // header -> templateFieldName
    private Long templateId;
    private List<Integer> selectedRowIndexes; // které opravdu commitnout (bez summary)
}