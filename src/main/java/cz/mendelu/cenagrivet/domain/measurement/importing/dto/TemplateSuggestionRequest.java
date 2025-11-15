package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;

/**
 * Payload pro návrh šablony na základě vložených dat.
 * TableIndex zatím ignorujeme (jednoduchý parser má jen 1 tabulku), ale necháváme pro budoucí multi-tab.
 */
@Data
public class TemplateSuggestionRequest {
    private String sourceType;   // text | csv | xlsx
    private String rawText;
    private String fileBase64;
    private String delimiter;
    private Integer headerRowIndex; // možný override (default 0)
    private Integer tableIndex;     // pro budoucí multi-table
}