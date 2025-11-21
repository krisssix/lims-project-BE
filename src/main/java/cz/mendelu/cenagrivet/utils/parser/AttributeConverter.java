package cz.mendelu.cenagrivet.utils.parser;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * Utility class for converting string values to appropriate data types.
 * Provides type inference and conversion functionality.
 */
public class AttributeConverter {

    private static final List<DateTimeFormatter> DATE_FORMATTERS = Arrays.asList(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ISO_INSTANT,
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd")
    );

    /**
     * Infer the data type from a header name.
     * 
     * @param headerName the header name to analyze
     * @return the inferred DataType
     */
    public static DataType inferTypeFromHeader(String headerName) {
        if (headerName == null || headerName.isEmpty()) {
            return DataType.TEXT;
        }

        String lower = headerName.toLowerCase().trim();

        // File-related headers
        if (lower.contains("file") || lower.contains("filename") || 
            lower.contains("path") || lower.endsWith(".txt") || 
            lower.endsWith(".csv") || lower.endsWith(".dat")) {
            return DataType.FILE;
        }

        // Date/time headers
        if (lower.contains("date") || lower.contains("time") || 
            lower.contains("timestamp") || lower.equals("ts")) {
            return DataType.DATE;
        }

        // Boolean headers
        if (lower.contains("flag") || lower.contains("enabled") || 
            lower.contains("disabled") || lower.contains("active") ||
            lower.startsWith("is") || lower.startsWith("has")) {
            return DataType.BOOLEAN;
        }

        // Numeric headers
        if (lower.contains("count") || lower.contains("index") || 
            lower.contains("id") || lower.equals("no") || 
            lower.equals("number") || lower.equals("#")) {
            return DataType.INTEGER;
        }

        if (lower.contains("value") || lower.contains("measurement") ||
            lower.contains("amount") || lower.contains("level") ||
            lower.contains("rate") || lower.contains("ratio") ||
            lower.contains("percent")) {
            return DataType.FLOAT;
        }

        return DataType.TEXT;
    }

    /**
     * Infer the data type from a value string.
     * 
     * @param value the value to analyze
     * @return the inferred DataType
     */
    public static DataType inferTypeFromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return DataType.TEXT;
        }

        String trimmed = value.trim();

        // Check for boolean (but not numeric 0/1 which should be integers)
        if (trimmed.equalsIgnoreCase("true") || trimmed.equalsIgnoreCase("false") ||
            trimmed.equalsIgnoreCase("yes") || trimmed.equalsIgnoreCase("no")) {
            return DataType.BOOLEAN;
        }

        // Check for integer
        try {
            Long.parseLong(trimmed);
            return DataType.INTEGER;
        } catch (NumberFormatException e) {
            // Not an integer
        }

        // Check for float
        try {
            Double.parseDouble(trimmed);
            return DataType.FLOAT;
        } catch (NumberFormatException e) {
            // Not a float
        }

        // Check for date
        if (isDate(trimmed)) {
            return DataType.DATE;
        }

        // Check for file path
        if (trimmed.contains("/") || trimmed.contains("\\") || 
            trimmed.matches(".*\\.[a-zA-Z0-9]{2,4}$")) {
            return DataType.FILE;
        }

        return DataType.TEXT;
    }

    /**
     * Infer the best data type considering both header and value.
     * 
     * @param headerName the header name
     * @param value the value
     * @return the inferred DataType
     */
    public static DataType inferType(String headerName, String value) {
        DataType headerType = inferTypeFromHeader(headerName);
        DataType valueType = inferTypeFromValue(value);

        // If header suggests a specific type, prefer it
        if (headerType != DataType.TEXT) {
            return headerType;
        }

        return valueType;
    }

    /**
     * Convert a string value to the specified data type.
     * 
     * @param value the string value to convert
     * @param type the target data type
     * @return the converted value as Object
     * @throws IllegalArgumentException if conversion fails
     */
    public static Object convert(String value, DataType type) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        String trimmed = value.trim();

        try {
            switch (type) {
                case INTEGER:
                    return Long.parseLong(trimmed);
                case FLOAT:
                    return Double.parseDouble(trimmed);
                case BOOLEAN:
                    return parseBoolean(trimmed);
                case DATE:
                    return parseDate(trimmed);
                case FILE:
                case TEXT:
                default:
                    return trimmed;
            }
        } catch (Exception e) {
            throw new IllegalArgumentException(
                "Cannot convert value '" + value + "' to type " + type, e);
        }
    }

    /**
     * Parse a boolean value from various string representations.
     * 
     * @param value the string to parse
     * @return the boolean value
     */
    private static Boolean parseBoolean(String value) {
        String lower = value.toLowerCase().trim();
        if (lower.equals("true") || lower.equals("yes") || lower.equals("1")) {
            return true;
        }
        if (lower.equals("false") || lower.equals("no") || lower.equals("0")) {
            return false;
        }
        throw new IllegalArgumentException("Invalid boolean value: " + value);
    }

    /**
     * Parse a date value using various date formats.
     * 
     * @param value the string to parse
     * @return the parsed date/time as Instant
     */
    private static Instant parseDate(String value) {
        // Try ISO Instant first
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            // Continue to other formats
        }

        // Try LocalDateTime formats
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                LocalDateTime dateTime = LocalDateTime.parse(value, formatter);
                return dateTime.atZone(java.time.ZoneId.systemDefault()).toInstant();
            } catch (DateTimeParseException e) {
                // Continue to next format
            }
        }

        // Try LocalDate formats
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                LocalDate date = LocalDate.parse(value, formatter);
                return date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
            } catch (DateTimeParseException e) {
                // Continue to next format
            }
        }

        throw new IllegalArgumentException("Cannot parse date: " + value);
    }

    /**
     * Check if a string represents a date value.
     * 
     * @param value the string to check
     * @return true if the value can be parsed as a date
     */
    private static boolean isDate(String value) {
        try {
            parseDate(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Normalize a header name to a consistent format.
     * Removes special characters, converts to lowercase with underscores.
     * 
     * @param header the header to normalize
     * @return the normalized header
     */
    public static String normalizeHeader(String header) {
        if (header == null || header.isEmpty()) {
            return "";
        }

        return header.trim()
                .replaceAll("[^a-zA-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "")
                .toLowerCase();
    }
}