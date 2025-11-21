package cz.mendelu.cenagrivet.utils.parser;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Container for all parsed data from a measurement sample file.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ParsedData {
    private List<ParsedDataBlock> blocks = new ArrayList<>();
    private Map<String, Object> globalMetadata = new LinkedHashMap<>();
    private List<String> validationErrors = new ArrayList<>();
    private String delimiter;

    /**
     * Add a data block.
     * 
     * @param block the block to add
     */
    public void addBlock(ParsedDataBlock block) {
        blocks.add(block);
    }

    /**
     * Add global metadata.
     * 
     * @param key the metadata key
     * @param value the metadata value
     */
    public void addGlobalMetadata(String key, Object value) {
        globalMetadata.put(key, value);
    }

    /**
     * Add a validation error.
     * 
     * @param error the error message
     */
    public void addValidationError(String error) {
        validationErrors.add(error);
    }

    /**
     * Check if parsing was successful.
     * 
     * @return true if there are no validation errors
     */
    public boolean isValid() {
        return validationErrors.isEmpty();
    }

    /**
     * Get the number of data blocks.
     * 
     * @return the block count
     */
    public int getBlockCount() {
        return blocks.size();
    }
}