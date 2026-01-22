package cz.mendelu.cenagrivet.utils.parser;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * pomocná třída pro převod řetězcových hodnot na odpovídající datové typy.
 * poskytuje funkce pro odvozování typů a jejich převod.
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
            DateTimeFormatter.ofPattern("yyyy/MM/dd"));

    /**
     * odvodí datový typ z názvu hlavičky.
     * 
     * @param headerName název hlavičky k analýze
     * @return odvozený datatype
     */
    public static DataType inferTypeFromHeader(String headerName) {
        if (headerName == null || headerName.isEmpty()) {
            return DataType.TEXT;
        }

        String lower = headerName.toLowerCase().trim();

        // hlavičky související se soubory
        if (lower.contains("file") || lower.contains("filename") ||
                lower.contains("path") || lower.endsWith(".txt") ||
                lower.endsWith(".csv") || lower.endsWith(".dat")) {
            return DataType.FILE;
        }

        // hlavičky pro datum/čas
        if (lower.contains("date") || lower.contains("time") ||
                lower.contains("timestamp") || lower.equals("ts")) {
            return DataType.DATE;
        }

        // boolean hlavičky (ano/ne)
        if (lower.contains("flag") || lower.contains("enabled") ||
                lower.contains("disabled") || lower.contains("active") ||
                lower.startsWith("is") || lower.startsWith("has")) {
            return DataType.BOOLEAN;
        }

        // číselné hlavičky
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
     * odvodí datový typ z hodnoty řetězce.
     * 
     * @param value hodnota k analýze
     * @return odvozený datatype
     */
    public static DataType inferTypeFromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return DataType.TEXT;
        }

        String trimmed = value.trim();

        // kontrola pro boolean (ale ne číselné 0/1, které by měly být celá čísla)
        if (trimmed.equalsIgnoreCase("true") || trimmed.equalsIgnoreCase("false") ||
                trimmed.equalsIgnoreCase("yes") || trimmed.equalsIgnoreCase("no")) {
            return DataType.BOOLEAN;
        }

        // kontrola pro celé číslo
        try {
            Long.parseLong(trimmed);
            return DataType.INTEGER;
        } catch (NumberFormatException e) {
            // není celé číslo
        }

        // kontrola pro desetinné číslo
        try {
            Double.parseDouble(trimmed);
            return DataType.FLOAT;
        } catch (NumberFormatException e) {
            // není desetinné číslo
        }

        // kontrola pro datum
        if (isDate(trimmed)) {
            return DataType.DATE;
        }

        // kontrola pro cestu k souboru
        if (trimmed.contains("/") || trimmed.contains("\\") ||
                trimmed.matches(".*\\.[a-zA-Z0-9]{2,4}$")) {
            return DataType.FILE;
        }

        return DataType.TEXT;
    }

    /**
     * odvodí nejvhodnější datový typ s ohledem na hlavičku i hodnotu.
     * 
     * @param headerName název hlavičky
     * @param value      hodnota
     * @return odvozený datatype
     */
    public static DataType inferType(String headerName, String value) {
        DataType headerType = inferTypeFromHeader(headerName);
        DataType valueType = inferTypeFromValue(value);

        // pokud hlavička naznačuje konkrétní typ, upřednostnit jej
        if (headerType != DataType.TEXT) {
            return headerType;
        }

        return valueType;
    }

    /**
     * převede řetězcovou hodnotu na zadaný datový typ.
     * 
     * @param value řetězcová hodnota k převodu
     * @param type  cílový datový typ
     * @return převedená hodnota jako objekt
     * @throws IllegalArgumentException pokud převod selže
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
                    "nelze převést hodnotu '" + value + "' na typ " + type, e);
        }
    }

    /**
     * parsuje boolean hodnotu z různých řetězcových reprezentací.
     * 
     * @param value řetězec k parsování
     * @return boolean hodnota
     */
    private static Boolean parseBoolean(String value) {
        String lower = value.toLowerCase().trim();
        if (lower.equals("true") || lower.equals("yes") || lower.equals("1")) {
            return true;
        }
        if (lower.equals("false") || lower.equals("no") || lower.equals("0")) {
            return false;
        }
        throw new IllegalArgumentException("neplatná boolean hodnota: " + value);
    }

    /**
     * parsuje hodnotu data pomocí různých formátů data.
     * 
     * @param value řetězec k parsování
     * @return zparsované datum/čas jako instant
     */
    private static Instant parseDate(String value) {
        // nejdříve zkusit iso instant
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            // pokračovat k dalším formátům
        }

        // zkusit formáty localdatetime
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                LocalDateTime dateTime = LocalDateTime.parse(value, formatter);
                return dateTime.atZone(java.time.ZoneId.systemDefault()).toInstant();
            } catch (DateTimeParseException e) {
                // pokračovat k dalšímu formátu
            }
        }

        // zkusit formáty localdate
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
     * zkontroluje, zda řetězec představuje hodnotu data.
     * 
     * @param value řetězec ke kontrole
     * @return true, pokud lze hodnotu zparsovat jako datum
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
     * normalizuje název hlavičky na konzistentní formát.
     * odstraní speciální znaky, převede na malá písmena s podtržítky.
     * 
     * @param header hlavička k normalizaci
     * @return normalizovaná hlavička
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