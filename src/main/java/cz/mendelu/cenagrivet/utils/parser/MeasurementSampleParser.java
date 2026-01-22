package cz.mendelu.cenagrivet.utils.parser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * flexibilní parser pro data z měření.
 * automaticky detekuje oddělovače, odvozuje datové typy a extrahuje
 * strukturované informace.
 */
public class MeasurementSampleParser {

    private static final String[] COMMON_DELIMITERS = { "\t", ",", ";", "|", "\\s+" };
    private static final Pattern METADATA_PATTERN = Pattern.compile("^([^:]+):\\s*(.+)$");
    private static final int MIN_DELIMITER_OCCURRENCES = 2;

    /**
     * parsuje data měření ze stringu.
     * 
     * @param input vstupní řetězec dat
     * @return parseddata obsahující všechny zparsované informace
     */
    public ParsedData parse(String input) {
        ParsedData result = new ParsedData();

        if (input == null || input.trim().isEmpty()) {
            result.addValidationError("vstup je prázdný nebo null");
            return result;
        }

        try {
            List<String> lines = readLines(input);
            if (lines.isEmpty()) {
                result.addValidationError("ve vstupu nebyly nalezeny žádné řádky");
                return result;
            }

            // detekce oddělovače
            String delimiter = detectDelimiter(lines);
            result.setDelimiter(delimiter);

            // zpracování řádků do bloků
            processLines(lines, delimiter, result);

        } catch (Exception e) {
            result.addValidationError("chyba při parsování: " + e.getMessage());
        }

        return result;
    }

    /**
     * načte vstup do seznamu řádků.
     * 
     * @param input vstupní řetězec
     * @return seznam řádků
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
     * detekuje oddělovač použitý v datech.
     * 
     * @param lines vstupní řádky
     * @return detekovaný oddělovač
     */
    private String detectDelimiter(List<String> lines) {
        Map<String, Integer> delimiterCounts = new HashMap<>();

        // vzorek prvních několika neprázdných řádků
        int sampleSize = Math.min(10, lines.size());
        for (int i = 0; i < sampleSize; i++) {
            String line = lines.get(i);
            if (line.trim().isEmpty() || isMetadataLine(line)) {
                continue;
            }

            // kontrola každého oddělovače (tabulátor má prioritu díky pořadí v poli)
            for (String delimiter : COMMON_DELIMITERS) {
                String[] parts;
                if (delimiter.equals("\\s+")) {
                    // použít prázdné znaky jako oddělovač pouze pokud nebyl nalezen žádný jiný
                    // oddělovač
                    parts = line.split(delimiter);
                } else {
                    parts = line.split(Pattern.quote(delimiter));
                }

                if (parts.length > 1) {
                    delimiterCounts.merge(delimiter, parts.length, Integer::sum);
                }
            }
        }

        // upřednostnit konkrétní oddělovače před obecnými prázdnými znaky
        // odstranit prázdné znaky, pokud máme jiné oddělovače s podobným počtem výskytů
        if (delimiterCounts.size() > 1 && delimiterCounts.containsKey("\\s+")) {
            Integer wsCount = delimiterCounts.get("\\s+");
            for (Map.Entry<String, Integer> entry : delimiterCounts.entrySet()) {
                if (!entry.getKey().equals("\\s+") && entry.getValue() >= wsCount * 0.8) {
                    delimiterCounts.remove("\\s+");
                    break;
                }
            }
        }

        // najít nejčastější oddělovač
        return delimiterCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("\t");
    }

    /**
     * zpracuje řádky do datových bloků.
     * 
     * @param lines     vstupní řádky
     * @param delimiter detekovaný oddělovač
     * @param result    objekt parseddata k naplnění
     */
    private void processLines(List<String> lines, String delimiter, ParsedData result) {
        ParsedDataBlock currentBlock = null;
        List<ParsedColumn> currentColumns = null;
        int blockCounter = 0;
        int rowCounter = 0;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();

            // přeskočit prázdné řádky (mohou signalizovat konec bloku)
            if (line.isEmpty()) {
                if (currentBlock != null && currentBlock.getRowCount() > 0) {
                    result.addBlock(currentBlock);
                    currentBlock = null;
                    currentColumns = null;
                    rowCounter = 0;
                }
                continue;
            }

            // kontrola řádků s metadaty
            if (isMetadataLine(line)) {
                String[] metadata = parseMetadataLine(line);
                if (currentBlock != null) {
                    currentBlock.addMetadata(metadata[0], metadata[1]);
                } else {
                    result.addGlobalMetadata(metadata[0], metadata[1]);
                }
                continue;
            }

            // parsování řádku
            String[] parts = splitLine(line, delimiter);

            // If no current block, this might be a header or start of new block
            if (currentBlock == null) {
                blockCounter++;
                ParsedDataBlock.BlockType blockType = inferBlockType(line, parts);
                String identifier = extractBlockIdentifier(line, blockType, blockCounter);
                currentBlock = new ParsedDataBlock(blockType, identifier);

                // check jestli se jedná o header
                if (looksLikeHeader(parts)) {
                    currentColumns = parseHeaders(parts);
                    for (ParsedColumn column : currentColumns) {
                        currentBlock.addColumn(column);
                    }
                    continue;
                }
            }

            // parsování datového řádku
            if (currentBlock != null) {
                try {
                    ParsedRow row = parseDataRow(parts, currentColumns, rowCounter++);
                    if (row != null) {
                        currentBlock.addRow(row);
                    }
                } catch (Exception e) {
                    result.addValidationError("chyba při parsování řádku " + (i + 1) + ": " + e.getMessage());
                }
            }
        }

        // přidat poslední blok, pokud existuje
        if (currentBlock != null && currentBlock.getRowCount() > 0) {
            result.addBlock(currentBlock);
        }
    }

    /**
     * rozdělí řádek podle oddělovače.
     * 
     * @param line      řádek k rozdělení
     * @param delimiter oddělovač
     * @return pole částí
     */
    private String[] splitLine(String line, String delimiter) {
        if (delimiter.equals("\\s+")) {
            return line.trim().split(delimiter);
        } else {
            return line.split(Pattern.quote(delimiter), -1);
        }
    }

    /**
     * zkontroluje, zda je řádek řádkem metadat (formát klíč: hodnota).
     * 
     * @param line řádek ke kontrole
     * @return true, pokud jde o řádek metadat
     */
    private boolean isMetadataLine(String line) {
        return METADATA_PATTERN.matcher(line).matches() && !line.contains("\t") &&
                !line.contains(",") && !line.contains(";");
    }

    /**
     * zparsuje řádek metadat.
     * 
     * @param line řádek metadat
     * @return pole s [klíč, hodnota]
     */
    private String[] parseMetadataLine(String line) {
        java.util.regex.Matcher matcher = METADATA_PATTERN.matcher(line);
        if (matcher.matches()) {
            return new String[] { matcher.group(1).trim(), matcher.group(2).trim() };
        }
        return new String[] { "unknown", line };
    }

    /**
     * odvodí typ bloku z obsahu řádku.
     * 
     * @param line  řádek
     * @param parts rozdělené části
     * @return odvozený blocktype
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

        // výchozí nastavení na tabulku, pokud to vypadá jako strukturovaná data
        if (parts.length > 1) {
            return ParsedDataBlock.BlockType.TABLE;
        }

        return ParsedDataBlock.BlockType.UNKNOWN;
    }

    /**
     * extrahuje smysluplný identifikátor pro blok.
     * 
     * @param line      řádek
     * @param blockType typ bloku
     * @param counter   čítač bloků
     * @return identifikátor
     */
    private String extractBlockIdentifier(String line, ParsedDataBlock.BlockType blockType, int counter) {
        // pokusit se extrahovat identifikátor z řádku (např. "tabulka: vzorek1" ->
        // "vzorek1")
        if (line.contains(":")) {
            String[] parts = line.split(":", 2);
            if (parts.length > 1) {
                String id = parts[1].trim();
                if (!id.isEmpty() && id.length() < 50) {
                    return id;
                }
            }
        }

        // výchozí identifikátor
        return blockType.name().toLowerCase() + "_" + counter;
    }

    /**
     * zkontroluje, zda části vypadají jako řádek hlavičky.
     * 
     * @param parts části ke kontrole
     * @return true, pokud to vypadá jako hlavička
     */
    private boolean looksLikeHeader(String[] parts) {
        if (parts.length < 2) {
            return false;
        }

        // kontrola, zda jsou většinou nečíselné a neprázdné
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

        // hlavička, pokud je většina polí nečíselných a alespoň polovina neprázdných
        return nonEmptyCount >= parts.length / 2 &&
                nonNumericCount >= nonEmptyCount * 0.7;
    }

    /**
     * zparsuje řádek hlavičky do sloupců.
     * 
     * @param parts části hlavičky
     * @return seznam objektů parsedcolumn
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
     * zparsuje datový řádek.
     * 
     * @param parts     části řádku
     * @param columns   sloupce (mohou být null, pokud nejsou hlavičky)
     * @param rowNumber číslo řádku
     * @return objekt parsedrow
     */
    private ParsedRow parseDataRow(String[] parts, List<ParsedColumn> columns, int rowNumber) {
        ParsedRow row = new ParsedRow();
        row.setRowNumber(rowNumber);

        // pokud nejsou definovány žádné sloupce, vytvořit obecné sloupce
        if (columns == null || columns.isEmpty()) {
            columns = new ArrayList<>();
            for (int i = 0; i < parts.length; i++) {
                columns.add(new ParsedColumn("column_" + i, "column_" + i, DataType.TEXT, i));
            }
        }

        // zparsovat každé pole
        for (int i = 0; i < parts.length && i < columns.size(); i++) {
            String value = parts[i].trim();
            ParsedColumn column = columns.get(i);

            // zpracování prázdných hodnot
            if (value.isEmpty() || value.equalsIgnoreCase("null") ||
                    value.equalsIgnoreCase("n/a") || value.equals("-")) {
                row.addValue(column.getNormalizedHeader(), null, column.getDataType());
                continue;
            }

            // odvodit typ, pokud ještě není nastaven
            DataType type = column.getDataType();
            if (type == DataType.TEXT) {
                type = AttributeConverter.inferTypeFromValue(value);
            }

            // převod hodnoty
            try {
                Object convertedValue = AttributeConverter.convert(value, type);
                row.addValue(column.getNormalizedHeader(), convertedValue, type);
            } catch (IllegalArgumentException e) {
                // návrat k textu, pokud se převod nezdaří
                row.addValue(column.getNormalizedHeader(), value, DataType.TEXT);
            }
        }

        return row;
    }
}