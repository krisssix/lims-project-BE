package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import cz.mendelu.cenagrivet.domain.measurement.importing.dto.ImportStartRequest;
import cz.mendelu.cenagrivet.domain.measurement.importing.util.HeaderNormalizer;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class UniversalParser {

    // Statistiky které systém už počítá - budou skipnuty
    private static final Set<String> COMPUTED_STATS = Set.of(
            "mean", "avg", "average", "průměr",
            "std", "stddev", "std dev", "standard deviation", "směrodatná odchylka",
            "median", "medián",
            "min", "minimum",
            "max", "maximum",
            "rsd", "cv", "coefficient of variation", "variační koeficient",
            "sum", "součet",
            "count", "n", "počet",
            "variance", "var", "rozptyl"
    );

    private static final String[] UNIT_INDICATORS = new String[] {
            "°", "%", "mv", "mv)", "mV", "ms/cm", "s/cm", "mS", "mS/cm",
            "cm", "nm", "um", "µm", "µ", "μ", "ohm", "kda", "v", "a", "hz", "ppm", "/cm", "/vs", "vs",
            "mg", "kg", "g", "ml", "l", "mol", "mmol", "µmol", "mm", "m", "µl"
    };

    private static final Pattern STATS_ROW = Pattern.compile(
            "^(mean|std|std dev|stddev|rsd|median|avg|min|max|sum|count|variance|var|cv|coefficient|průměr|směrodatná|medián|minimum|maximum|součet|počet|rozptyl)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Map<Pattern, String> DEVICE_PATTERNS = Map.of(
            Pattern.compile("zetasizer", Pattern.CASE_INSENSITIVE), "ZETASIZER",
            Pattern.compile("spectrophotometer|spektrofotometr", Pattern.CASE_INSENSITIVE), "SPECTROPHOTOMETER",
            Pattern.compile("hplc", Pattern.CASE_INSENSITIVE), "HPLC",
            Pattern.compile("gc[\\s-]?ms", Pattern.CASE_INSENSITIVE), "GC-MS",
            Pattern.compile("microscop|mikroskop", Pattern.CASE_INSENSITIVE), "MICROSCOPE",
            Pattern.compile("ph[\\s-]? meter", Pattern.CASE_INSENSITIVE), "PH_METER",
            Pattern.compile("\\bM\\d{1,3}\\b", Pattern.CASE_INSENSITIVE), "GENERIC_M"
    );

    public List<ParsedTable> parse(ImportStartRequest req) {
        String text = sourceText(req);
        return parse(text, req.getDelimiter());
    }

    public List<ParsedTable> parse(String text, String preferredDelimiter) {
        if (text == null) text = "";
        String[] lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n", -1);

        // bloky oddělené prázdnými řádky
        List<int[]> blocks = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= lines.length; i++) {
            if (i == lines.length || lines[i].trim().isEmpty()) {
                if (i > start) blocks.add(new int[]{start, i - 1});
                start = i + 1;
            }
        }
        if (blocks.isEmpty() && lines.length > 0) blocks.add(new int[]{0, Math.max(0, lines.length - 1)});

        List<ParsedTable> tables = new ArrayList<>();
        int idx = 1;

        for (int[] b : blocks) {
            int bStart = b[0], bEnd = b[1];
            if (bEnd - bStart + 1 < 1) continue;

            String blockText = joinLines(lines, bStart, bEnd);
            String delimiter = detectDelimiter(blockText, preferredDelimiter);

            List<String> blockLines = new ArrayList<>();
            for (int i = bStart; i <= bEnd; i++) {
                if (! lines[i].trim().isEmpty()) blockLines.add(lines[i]);
            }
            if (blockLines.isEmpty()) continue;

            // Detect block type
            BlockType blockType = classifyBlock(blockLines, delimiter);

            if (blockType == BlockType.STATS) {
                // Parse as stats block
                ParsedTable t = parseStatsBlock(blockLines, delimiter, bStart, idx++);
                if (t != null) tables.add(t);
                continue;
            }

            if (blockType == BlockType.KV) {
                // Parse as key-value metadata block
                ParsedTable t = parseKvBlock(blockLines, bStart, idx++);
                if (t != null) tables.add(t);
                continue;
            }

            // Default: parse as table
            ParsedTable t = parseTableBlock(blockLines, delimiter, bStart, idx++);
            if (t != null) tables.add(t);
        }

        // Fallback: celý text jako „jedna tabulka"
        if (tables.isEmpty() && text != null && !text.isBlank()) {
            String delimiter = detectDelimiter(text, preferredDelimiter);
            String[] ls = text.split("\\r? \\n", -1);
            List<List<String>> grid = new ArrayList<>();
            for (String l : ls) {
                if (l.trim().isEmpty()) continue;
                grid.add(Arrays.stream(smartSplit(l, delimiter)).map(s -> s == null ? "" : s.trim()).toList());
            }
            if (! grid.isEmpty()) {
                List<String> headers = new ArrayList<>(grid.get(0));
                List<List<String>> rows = grid.size() > 1 ? filterStatsRows(grid.subList(1, grid.size())) : List.of();
                ParsedTable t = new ParsedTable();
                t.setTableName("Tabulka 1");
                t.setDelimiter(delimiter);
                t.setStartLineIndex(0);
                t.setHeaderRowIndex(0);
                t.setHeaders(headers);
                t.setNormalizedHeaders(headers.stream().map(HeaderNormalizer::normalize).toList());
                t.setRows(rows);
                tables.add(t);
            }
        }

        return tables;
    }

    private enum BlockType { TABLE, STATS, KV, SERIES }

    private BlockType classifyBlock(List<String> lines, String delimiter) {
        if (lines.isEmpty()) return BlockType.TABLE;

        // Check for KV block (key: value pairs)
        int kvCount = 0;
        for (String line : lines) {
            if (line.matches("^[^:=]+[:=][^:=]+$")) {
                kvCount++;
            }
        }
        if (kvCount >= lines.size() * 0.6) return BlockType.KV;

        // Check for stats block
        int statsCount = 0;
        for (String line : lines) {
            String[] parts = smartSplit(line, delimiter);
            if (parts.length > 0 && isComputedStat(parts[0].trim())) {
                statsCount++;
            }
        }
        if (statsCount >= lines.size() * 0.5 && statsCount >= 2) return BlockType.STATS;

        return BlockType.TABLE;
    }

    private boolean isComputedStat(String value) {
        if (value == null) return false;
        String lower = value.toLowerCase(Locale.ROOT).trim();

        // Exact match
        if (COMPUTED_STATS.contains(lower)) return true;

        // Prefix match
        for (String stat : COMPUTED_STATS) {
            if (lower.startsWith(stat)) return true;
        }

        return false;
    }

    private List<List<String>> filterStatsRows(List<List<String>> rows) {
        return rows.stream()
                .filter(row -> {
                    if (row.isEmpty()) return true;
                    String first = row.get(0);
                    return first == null || !isComputedStat(first);
                })
                .collect(Collectors.toList());
    }

    private ParsedTable parseStatsBlock(List<String> lines, String delimiter, int startLine, int idx) {
        ParsedTable t = new ParsedTable();
        t.setTableName("Statistika " + idx);
        t.setDelimiter(delimiter);
        t.setStartLineIndex(startLine);
        t.setHeaderRowIndex(0);
        t.setStats(true);

        // First line might be header
        if (! lines.isEmpty()) {
            String[] firstParts = smartSplit(lines.get(0), delimiter);
            t.setHeaders(Arrays.stream(firstParts).map(s -> s == null ?  "" : s.trim()).toList());
            t.setNormalizedHeaders(t.getHeaders().stream().map(HeaderNormalizer::normalize).toList());
        }

        // Remaining lines as rows, but mark which are skipped
        List<List<String>> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String[] parts = smartSplit(lines.get(i), delimiter);
            List<String> row = Arrays.stream(parts).map(s -> s == null ? "" : s.trim()).toList();

            // Skip rows for computed stats
            if (! row.isEmpty() && isComputedStat(row.get(0))) {
                continue; // Skip this row
            }
            rows.add(row);
        }
        t.setRows(rows);

        return t;
    }

    private ParsedTable parseKvBlock(List<String> lines, int startLine, int idx) {
        ParsedTable t = new ParsedTable();
        t.setTableName("Metadata " + idx);
        t.setStartLineIndex(startLine);
        t.setHeaderRowIndex(0);
        t.setHeaders(List.of("Klíč", "Hodnota"));
        t.setNormalizedHeaders(List.of("key", "value"));

        List<List<String>> rows = new ArrayList<>();
        for (String line : lines) {
            var match = Pattern.compile("^([^:=]+)[:=](.+)$").matcher(line.trim());
            if (match.matches()) {
                rows.add(List.of(match.group(1).trim(), match.group(2).trim()));
            }
        }
        t.setRows(rows);

        return t;
    }

    private ParsedTable parseTableBlock(List<String> lines, String delimiter, int startLine, int idx) {
        List<List<String>> grid = new ArrayList<>();
        for (String line : lines) {
            String[] parts = smartSplit(line, delimiter);
            List<String> row = Arrays.stream(parts).map(s -> s == null ? "" : s.trim()).collect(Collectors.toList());
            boolean any = row.stream().anyMatch(v -> v != null && !v.isBlank());
            if (any) grid.add(row);
        }
        if (grid.isEmpty()) return null;

        // Find header row
        int candidateHeader = findHeaderRow(grid);
        if (candidateHeader == -1) candidateHeader = 0;

        List<String> headerRow0 = grid.get(candidateHeader);
        List<String> mergedHeaders = new ArrayList<>(headerRow0);
        int dataStart = candidateHeader + 1;

        // Check for unit row
        if (dataStart < grid.size()) {
            List<String> nextRow = grid.get(dataStart);
            if (looksLikeUnitRow(nextRow.toArray(new String[0]))) {
                mergedHeaders = mergeHeadersWithUnits(headerRow0, nextRow);
                dataStart++;
            }
        }

        // Normalize row lengths and filter stats
        int cols = mergedHeaders.size();
        List<List<String>> rows = new ArrayList<>();
        for (int r = dataStart; r < grid.size(); r++) {
            List<String> row = grid.get(r);

            // Skip stats rows
            if (! row.isEmpty() && isComputedStat(row.get(0))) {
                continue;
            }

            // Normalize length
            if (row.size() < cols) {
                List<String> copy = new ArrayList<>(row);
                while (copy.size() < cols) copy.add("");
                row = copy;
            } else if (row.size() > cols) {
                row = new ArrayList<>(row.subList(0, cols));
            }
            rows.add(row);
        }

        ParsedTable t = new ParsedTable();
        t.setTableName("Tabulka " + idx);
        t.setDelimiter(delimiter);
        t.setStartLineIndex(startLine);
        t.setHeaderRowIndex(candidateHeader);
        t.setHeaders(mergedHeaders);
        t.setNormalizedHeaders(mergedHeaders.stream().map(HeaderNormalizer::normalize).toList());
        t.setRows(rows);
        t.setStats(false);

        return t;
    }

    private int findHeaderRow(List<List<String>> grid) {
        for (int i = 0; i < grid.size(); i++) {
            List<String> row = grid.get(i);
            int cols = countNonEmpty(row.toArray(new String[0]));
            if (cols >= 2) {
                int okNext = 0;
                for (int k = 1; k <= 2 && (i + k) < grid.size(); k++) {
                    int colsNext = countNonEmpty(grid.get(i + k).toArray(new String[0]));
                    if (colsNext >= Math.max(2, cols - 1)) okNext++;
                }
                if (okNext >= 1) return i;
            }
        }
        return -1;
    }

    private List<String> mergeHeadersWithUnits(List<String> headers, List<String> units) {
        List<String> result = new ArrayList<>();
        int offset = Math.max(0, headers.size() - units.size());

        for (int c = 0; c < headers.size(); c++) {
            String base = headers.get(c) == null ? "" : headers.get(c).trim();
            int unitIdx = c - offset;
            String unit = (unitIdx >= 0 && unitIdx < units.size()) ?  units.get(unitIdx).trim() : "";

            if (! unit.isEmpty() && !base.contains(unit)) {
                result.add(base.isBlank() ? unit : base + " (" + unit + ")");
            } else {
                result.add(base);
            }
        }

        return result;
    }

    private String sourceText(ImportStartRequest req) {
        if (req == null) return "";
        if ("text".equalsIgnoreCase(req.getSourceType())) {
            return Optional.ofNullable(req.getRawText()).orElse("");
        }
        String b64 = Optional.ofNullable(req.getFileBase64()).orElse("");
        if (b64.isBlank()) return "";
        try {
            byte[] bytes = Base64.getDecoder().decode(b64);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private static String joinLines(String[] lines, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i <= to; i++) {
            sb.append(lines[i]);
            if (i < to) sb.append('\n');
        }
        return sb.toString();
    }

    private static String detectDelimiter(String raw, String preferred) {
        if (preferred != null && ! preferred.isBlank()) return preferred;
        if (raw == null) return ",";
        int semicol = count(raw, ';');
        int comma = count(raw, ',');
        int tab = count(raw, '\t');
        int max = Math.max(semicol, Math.max(comma, tab));
        if (max == semicol) return ";";
        if (max == tab) return "\t";
        if (Pattern.compile(" {2,}").matcher(raw).find()) return " ";
        return ",";
    }

    private static int count(String s, char c) {
        int cnt = 0;
        for (char ch : s.toCharArray()) if (ch == c) cnt++;
        return cnt;
    }

    private static String[] smartSplit(String line, String delimiter) {
        if (line == null) return new String[0];
        if (delimiter == null) delimiter = ",";
        if ("\t".equals(delimiter)) return line.split("\t", -1);
        if (delimiter.length() == 1 && line.indexOf(delimiter) >= 0) {
            return line.split(java.util.regex.Pattern.quote(delimiter), -1);
        }
        String[] parts = line.split("\\t| {2,}", -1);
        if (parts.length > 1) return parts;
        return line.split(" ", -1);
    }

    private static int countNonEmpty(String[] arr) {
        int n = 0;
        for (String s : arr) if (s != null && ! s.trim().isEmpty()) n++;
        return n;
    }

    private static boolean looksLikeUnitRow(String[] parts) {
        if (parts == null || parts.length == 0) return false;
        int unitCount = 0, nonEmpty = 0;
        for (String p : parts) {
            if (p == null) continue;
            String s = p.trim();
            if (s.isEmpty()) continue;
            nonEmpty++;
            String low = s.toLowerCase(Locale.ROOT);
            if (low.matches("^[+-]?\\d+(?:[\\.,]\\d+)?$")) continue; // čistě čísla nejsou jednotka
            boolean matched = false;
            for (String ind : UNIT_INDICATORS) {
                if (low.contains(ind)) { matched = true; break; }
            }
            if (matched) { unitCount++; continue; }
            if (low.length() <= 6 && low.matches("^[a-zµμ°/%\\-\\\\/]+$")) unitCount++;
            else if (low.contains("%") || low.contains("°") || low.contains("/")) unitCount++;
        }
        return nonEmpty > 0 && unitCount >= Math.max(1, Math.round(nonEmpty * 0.5f));
    }

    public String detectDevice(String text) {
        if (text == null) return null;
        for (Map.Entry<Pattern, String> entry : DEVICE_PATTERNS.entrySet()) {
            if (entry.getKey().matcher(text).find()) {
                return entry.getValue();
            }
        }
        return null;
    }
}