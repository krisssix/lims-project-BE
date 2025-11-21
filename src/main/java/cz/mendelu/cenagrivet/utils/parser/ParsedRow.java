package cz.mendelu.cenagrivet.utils.parser;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a single row of parsed data.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ParsedRow {
    private int rowNumber;
    private Map<String, Object> values = new LinkedHashMap<>();
    private Map<String, DataType> types = new LinkedHashMap<>();

    /**
     * Add a value to the row with its type.
     * 
     * @param columnName the column name
     * @param value the value
     * @param type the data type
     */
    public void addValue(String columnName, Object value, DataType type) {
        values.put(columnName, value);
        types.put(columnName, type);
    }

    /**
     * Get a value by column name.
     * 
     * @param columnName the column name
     * @return the value
     */
    public Object getValue(String columnName) {
        return values.get(columnName);
    }

    /**
     * Get the type for a column.
     * 
     * @param columnName the column name
     * @return the data type
     */
    public DataType getType(String columnName) {
        return types.get(columnName);
    }
}