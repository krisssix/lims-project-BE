package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * Výstup návrhu šablony pro FE.
 */
@Data
public class TemplateSuggestionResponse {

    @Data
    public static class TemplateField {
        private Integer orderIndex;
        private String type;
        private Boolean required;
        private String name;
    }

    private String tableName;
    private String templateName;
    private String deviceCode; // heuristicky extrahované (např. M12)
    private List<TemplateField> fields;
    private Map<String,String> suggestedMapping; // normalized header -> navržený field name
}