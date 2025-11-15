package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Návrh typu pro konkrétní sloupec (index, původní/normalizovaná hlavička, detekovaný typ).
 * Typy: float, int, bool, date, text, file
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ColumnSuggestion {
    private Integer index;
    private String headerRaw;
    private String headerNormalized;
    private String detectedType;
}