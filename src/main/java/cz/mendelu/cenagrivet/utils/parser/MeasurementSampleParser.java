package cz.mendelu.cenagrivet.utils.parser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Flexible parser for measurement sample data.
 * Automatically detects delimiters, infers data types, and extracts structured information.
 */
public class MeasurementSampleParser {

    private static final String[] COMMON_DELIMITERS = {"\t", ",", ";", "|", "\\s+"};
    private static final Pattern METADATA_PATTERN = Pattern.compile("^([^:]+):\\s*(.+)$");
    private static final int MIN_DELIMITER_OCCURRENCES = 2;

    /**
     * Parse measurement sample data from a string.
     * 
     * @param input the input data string
     * @return ParsedData containing all parsed information
     */
    public ParsedData parse(String input) {
        ParsedData result = new ParsedData();

        if (input == null || input.trim().isEmpty()) {
            result.addValidationError("Input is empty or null");
            return result;
        }

        try {
            List<String> lines = readLines(input);
            if (lines.isEmpty()) {
                result.addValidationError("No lines found in input");
                return result;
            }

            // Detect delimiter
            String delimiter = detectDelimiter(lines);
            result.setDelimiter(delimiter);

            // Process lines into blocks
            processLines(lines, delimiter, result);

        } catch (Exception e) {
            result.addValidationError("Parsing error: " + e.getMessage());
        }

        return result;
    }

    /**
     * Read input into lines.
     * 
     * @param input the input string
     * @return list of lines
     */
    private List<String> readLines(String input) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new StringReader(input))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }

    /**
     * Detect the delimiter used in the data.
     * 
     * @param lines the input lines
     * @return the detected delimiter
     */
    private String detectDelimiter(List<String> lines) {
        Map<String, Integer> delimiterCounts = new HashMap<>();

        // Sample first few non-empty lines
        int sampleSize = Math.min(10, lines.size());
        for (int i = 0; i < sampleSize; i++) {
            String line = lines.get(i);
            if (line.trim().isEmpty() || isMetadataLine(line)) {
                continue;
            }

            // Check each delimiter (tab has priority by being first in array)
            for (String delimiter : COMMON_DELIMITERS) {
                String[] parts;
                if (delimiter.equals("\\s+")) {
                    // Only use whitespace delimiter if no other delimiter found
                    parts = line.split(delimiter);
                } else {
                    parts = line.split(Pattern.quote(delimiter));
                }

                if (parts.length > 1) {
                    delimiterCounts.merge(delimiter, parts.length, Integer::sum);
                }
            }
        }

        // Prefer specific delimiters over generic whitespace
        // Remove whitespace if we have other delimiters with similar counts
        if (delimiterCounts.size() > 1 && delimiterCounts.containsKey("\\s+")) {
            Integer wsCount = delimiterCounts.get("\\s+");
            for (Map.Entry<String, Integer> entry : delimiterCounts.entrySet()) {
                if (!entry.getKey().equals("\\s+") && entry.getValue() >= wsCount * 0.8) {
                    delimiterCounts.remove("\\s+");
                    break;
                }
            }
        }

        // Find the most common delimiter
        return delimiterCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("\t");
    }

    /**
     * Process lines into data blocks.
     * 
     * @param lines the input lines
     * @param delimiter the detected delimiter
     * @param result the ParsedData to populate
     */
    private void processLines(List<String> lines, String delimiter, ParsedData result) {
        ParsedDataBlock currentBlock = null;
        List<ParsedColumn> currentColumns = null;
        int blockCounter = 0;
        int rowCounter = 0;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();

            // Skip empty lines (might signal end of block)
            if (line.isEmpty()) {
                if (currentBlock != null && currentBlock.getRowCount() > 0) {
                    result.addBlock(currentBlock);
                    currentBlock = null;
                    currentColumns = null;
                    rowCounter = 0;
                }
                continue;
            }

            // Check for metadata lines
            if (isMetadataLine(line)) {
                String[] metadata = parseMetadataLine(line);
                if (currentBlock != null) {
                    currentBlock.addMetadata(metadata[0], metadata[1]);
                } else {
                    result.addGlobalMetadata(metadata[0], metadata[1]);
                }
                continue;
            }

            // Parse the line
            String[] parts = splitLine(line, delimiter);

            // If no current block, this might be a header or start of new block
            if (currentBlock == null) {
                blockCounter++;
                ParsedDataBlock.BlockType blockType = inferBlockType(line, parts);
                String identifier = extractBlockIdentifier(line, blockType, blockCounter);
                currentBlock = new ParsedDataBlock(blockType, identifier);

                // Check if this line is a header
                if (looksLikeHeader(parts)) {
                    currentColumns = parseHeaders(parts);
                    for (ParsedColumn column : currentColumns) {
                        currentBlock.addColumn(column);
                    }
                    continue;
                }
            }

            // Parse data row
            if (currentBlock != null) {
                try {
                    ParsedRow row = parseDataRow(parts, currentColumns, rowCounter++);
                    if (row != null) {
                        currentBlock.addRow(row);
                    }
                } catch (Exception e) {
                    result.addValidationError("Error parsing line " + (i + 1) + ": " + e.getMessage());
                }
            }
        }

        // Add last block if exists
        if (currentBlock != null && currentBlock.getRowCount() > 0) {
            result.addBlock(currentBlock);
        }
    }

    /**
     * Split a line by delimiter.
     * 
     * @param line the line to split
     * @param delimiter the delimiter
     * @return array of parts
     */
    private String[] splitLine(String line, String delimiter) {
        if (delimiter.equals("\\s+")) {
            return line.trim().split(delimiter);
        } else {
            return line.split(Pattern.quote(delimiter), -1);
        }
    }

    /**
     * Check if a line is a metadata line (key: value format).
     * 
     * @param line the line to check
     * @return true if it's a metadata line
     */
    private boolean isMetadataLine(String line) {
        return METADATA_PATTERN.matcher(line).matches() && !line.contains("\t") && 
               !line.contains(",") && !line.contains(";");
    }

    /**
     * Parse a metadata line.
     * 
     * @param line the metadata line
     * @return array with [key, value]
     */
    private String[] parseMetadataLine(String line) {
        java.util.regex.Matcher matcher = METADATA_PATTERN.matcher(line);
        if (matcher.matches()) {
            return new String[]{matcher.group(1).trim(), matcher.group(2).trim()};
        }
        return new String[]{"unknown", line};
    }

    /**
     * Infer the block type from the line content.
     * 
     * @param line the line
     * @param parts the split parts
     * @return the inferred BlockType
     */
    private ParsedDataBlock.BlockType inferBlockType(String line, String[] parts) {
        String lower = line.toLowerCase();

        if (lower.contains("peak") || lower.contains("peaks")) {
            return ParsedDataBlock.BlockType.PEAKS;
        }
        if (lower.contains("stat") || lower.contains("statistics") || 
            lower.contains("summary")) {
            return ParsedDataBlock.BlockType.STATS;
        }
        if (lower.contains("series") || lower.contains("time series") || 
            lower.contains("sequence")) {
            return ParsedDataBlock.BlockType.SERIES;
        }
        if (lower.contains("metadata") || lower.contains("info") || 
            lower.contains("header")) {
            return ParsedDataBlock.BlockType.METADATA;
        }

        // Default to table if it looks like structured data
        if (parts.length > 1) {
            return ParsedDataBlock.BlockType.TABLE;
        }

        return ParsedDataBlock.BlockType.UNKNOWN;
    }

    /**
     * Extract a meaningful identifier for the block.
     * 
     * @param line the line
     * @param blockType the block type
     * @param counter the block counter
     * @return the identifier
     */
    private String extractBlockIdentifier(String line, ParsedDataBlock.BlockType blockType, int counter) {
        // Try to extract identifier from line (e.g., "Table: Sample1" -> "Sample1")
        if (line.contains(":")) {
            String[] parts = line.split(":", 2);
            if (parts.length > 1) {
                String id = parts[1].trim();
                if (!id.isEmpty() && id.length() < 50) {
                    return id;
                }
            }
        }

        // Default identifier
        return blockType.name().toLowerCase() + "_" + counter;
    }

    /**
     * Check if parts look like a header row.
     * 
     * @param parts the parts to check
     * @return true if it looks like a header
     */
    private boolean looksLikeHeader(String[] parts) {
        if (parts.length < 2) {
            return false;
        }

        // Check if mostly non-numeric and non-empty
        int nonNumericCount = 0;
        int nonEmptyCount = 0;

        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                nonEmptyCount++;
                try {
                    Double.parseDouble(trimmed);
                } catch (NumberFormatException e) {
                    nonNumericCount++;
                }
            }
        }

        // Header if most fields are non-numeric and at least half are non-empty
        return nonEmptyCount >= parts.length / 2 && 
               nonNumericCount >= nonEmptyCount * 0.7;
    }

    /**
     * Parse header row into columns.
     * 
     * @param parts the header parts
     * @return list of ParsedColumn objects
     */
    private List<ParsedColumn> parseHeaders(String[] parts) {
        List<ParsedColumn> columns = new ArrayList<>();

        for (int i = 0; i < parts.length; i++) {
            String header = parts[i].trim();
            if (header.isEmpty()) {
                header = "column_" + i;
            }

            String normalized = AttributeConverter.normalizeHeader(header);
            DataType inferredType = AttributeConverter.inferTypeFromHeader(header);

            columns.add(new ParsedColumn(header, normalized, inferredType, i));
        }

        return columns;
    }

    /**
     * Parse a data row.
     * 
     * @param parts the row parts
     * @param columns the columns (may be null if no headers)
     * @param rowNumber the row number
     * @return ParsedRow object
     */
    private ParsedRow parseDataRow(String[] parts, List<ParsedColumn> columns, int rowNumber) {
        ParsedRow row = new ParsedRow();
        row.setRowNumber(rowNumber);

        // If no columns defined, create generic columns
        if (columns == null || columns.isEmpty()) {
            columns = new ArrayList<>();
            for (int i = 0; i < parts.length; i++) {
                columns.add(new ParsedColumn("column_" + i, "column_" + i, DataType.TEXT, i));
            }
        }

        // Parse each field
        for (int i = 0; i < parts.length && i < columns.size(); i++) {
            String value = parts[i].trim();
            ParsedColumn column = columns.get(i);

            // Handle empty values
            if (value.isEmpty() || value.equalsIgnoreCase("null") || 
                value.equalsIgnoreCase("n/a") || value.equals("-")) {
                row.addValue(column.getNormalizedHeader(), null, column.getDataType());
                continue;
            }

            // Infer type if not already set
            DataType type = column.getDataType();
            if (type == DataType.TEXT) {
                type = AttributeConverter.inferTypeFromValue(value);
            }

            // Convert value
            try {
                Object convertedValue = AttributeConverter.convert(value, type);
                row.addValue(column.getNormalizedHeader(), convertedValue, type);
            } catch (IllegalArgumentException e) {
                // Fall back to text if conversion fails
                row.addValue(column.getNormalizedHeader(), value, DataType.TEXT);
            }
        }

        return row;
    }
}