package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import lombok.Data;

@Data
public class ColumnProfile {
    private int index;
    private String headerRaw;
    private String headerNormalized;
    private ColumnType detectedType;
    private int nonEmpty;
    private int numericCount;
    private int intCount;
    private int boolCount;
    private int dateCount;
}