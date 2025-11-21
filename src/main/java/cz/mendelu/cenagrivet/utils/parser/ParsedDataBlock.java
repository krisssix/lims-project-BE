package cz.mendelu.cenagrivet.utils.parser;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a block of parsed data (e.g., a table, stats section, or series).
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ParsedDataBlock {
    
    /**
     * Type of data block.
     */
    public enum BlockType {
        TABLE,
        STATS,
        SERIES,
        METADATA,
        PEAKS,
        UNKNOWN
    }

    private BlockType blockType;
    private String identifier;
    private List<ParsedColumn> columns = new ArrayList<>();
    private List<ParsedRow> rows = new ArrayList<>();
    private Map<String, Object> metadata = new LinkedHashMap<>();

    public ParsedDataBlock(BlockType blockType, String identifier) {
        this.blockType = blockType;
        this.identifier = identifier;
    }

    /**
     * Add a column to the block.
     * 
     * @param column the column to add
     */
    public void addColumn(ParsedColumn column) {
        columns.add(column);
    }

    /**
     * Add a row to the block.
     * 
     * @param row the row to add
     */
    public void addRow(ParsedRow row) {
        rows.add(row);
    }

    /**
     * Add metadata to the block.
     * 
     * @param key the metadata key
     * @param value the metadata value
     */
    public void addMetadata(String key, Object value) {
        metadata.put(key, value);
    }

    /**
     * Get the number of columns.
     * 
     * @return the column count
     */
    public int getColumnCount() {
        return columns.size();
    }

    /**
     * Get the number of rows.
     * 
     * @return the row count
     */
    public int getRowCount() {
        return rows.size();
    }
}