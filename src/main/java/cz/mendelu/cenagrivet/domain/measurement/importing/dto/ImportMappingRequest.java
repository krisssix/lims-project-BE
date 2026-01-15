package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;
import java.util.Map;
import java.util.List;

@Data
public class ImportMappingRequest {
    /** Mapování sloupců: header -> templateFieldName */
    private Map<String, String> mapping;

    /**
     * Mapování sérií: blockName -> seriesType (SIZE_DISTRIBUTION, X_INTENSITY, ...)
     */
    private Map<String, String> seriesMapping;

    private Long templateId;

    /** Které řádky commitnout (bez summary) */
    private List<Integer> selectedRowIndexes;
}