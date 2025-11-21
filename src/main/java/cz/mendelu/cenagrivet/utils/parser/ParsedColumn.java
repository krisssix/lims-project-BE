package cz.mendelu.cenagrivet.utils.parser;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a column in parsed data with header information and inferred type.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ParsedColumn {
    private String originalHeader;
    private String normalizedHeader;
    private DataType dataType;
    private int index;
}