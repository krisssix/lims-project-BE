package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import cz.mendelu.cenagrivet.domain.measurement.importing.dto.ImportStartRequest;
import cz.mendelu.cenagrivet.domain.measurement.importing.util.HeaderNormalizer;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class UniversalParser {

    private static final String[] UNIT_INDICATORS = new String[] {
            "°", "%", "mv", "mv)", "mV", "ms/cm", "s/cm", "mS", "mS/cm",
            "cm", "nm", "um", "µm", "µ", "μ", "ohm", "kda", "v", "a", "hz", "ppm", "/cm", "/vs", "vs"
    };
    private static final Pattern STATS_ROW = Pattern.compile("^(mean|std|std dev|stddev|rsd|median|avg)\\b", Pattern.CASE_INSENSITIVE);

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
                if (!lines[i].trim().isEmpty()) blockLines.add(lines[i]);
            }
            if (blockLines.isEmpty()) continue;

            // najdi kandidáta hlavičky (1. řádek s >=2 poli + další řádky mají podobný počet)
            int candidateHeader = -1;
            for (int i = 0; i < blockLines.size(); i++) {
                String[] parts = smartSplit(blockLines.get(i), delimiter);
                int cols = countNonEmpty(parts);
                if (cols >= 2) {
                    int okNext = 0;
                    for (int k = 1; k <= 2 && (i + k) < blockLines.size(); k++) {
                        int colsNext = countNonEmpty(smartSplit(blockLines.get(i + k), delimiter));
                        if (colsNext >= Math.max(2, cols - 1)) okNext++;
                    }
                    if (okNext >= 1) { candidateHeader = i; break; }
                }
            }
            if (candidateHeader == -1) {
                if (blockLines.size() >= 2) candidateHeader = 0;
                else continue;
            }

            // grid od hlavičky
            List<List<String>> grid = new ArrayList<>();
            for (int i = candidateHeader; i < blockLines.size(); i++) {
                String[] parts = smartSplit(blockLines.get(i), delimiter);
                List<String> row = Arrays.stream(parts).map(s -> s == null ? "" : s.trim()).collect(Collectors.toList());
                boolean any = row.stream().anyMatch(v -> v != null && !v.isBlank());
                if (any) grid.add(row);
            }
            if (grid.isEmpty()) continue;

            // multi-row header s jednotkami (right-align merge)
            List<String> headerRow0 = grid.get(0);
            List<String> mergedHeaders = new ArrayList<>(headerRow0);
            if (grid.size() > 1) {
                String[] nextParts = grid.get(1).toArray(new String[0]);
                if (looksLikeUnitRow(nextParts)) {
                    List<String> unitParts = Arrays.stream(nextParts).map(s -> s == null ? "" : s.trim()).collect(Collectors.toList());
                    int h = headerRow0.size(), u = unitParts.size();
                    int offset = Math.max(0, h - u); // zarovnání konce
                    for (int c = 0; c < h; c++) {
                        String base = headerRow0.get(c) == null ? "" : headerRow0.get(c).trim();
                        int unitIdx = c - offset;
                        String unit = (unitIdx >= 0 && unitIdx < u) ? unitParts.get(unitIdx) : "";
                        if (!unit.isEmpty()) mergedHeaders.set(c, base.isBlank() ? unit : base + " (" + unit + ")");
                        else mergedHeaders.set(c, base);
                    }
                    // data začínají po druhém řádku
                    List<List<String>> actualRows = new ArrayList<>();
                    for (int r = 2; r < grid.size(); r++) actualRows.add(grid.get(r));
                    grid = new ArrayList<>();
                    grid.add(mergedHeaders);
                    grid.addAll(actualRows);
                } else if (isStatsRow(grid.get(1))) {
                    // stats blok
                    ParsedTable t = new ParsedTable();
                    t.setTableName("stats " + idx++);
                    t.setDelimiter(delimiter);
                    t.setStartLineIndex(bStart);
                    t.setHeaderRowIndex(candidateHeader);
                    t.setHeaders(headerRow0.stream().map(s -> s == null ? "" : s.trim()).toList());
                    t.setNormalizedHeaders(t.getHeaders().stream().map(HeaderNormalizer::normalize).toList());
                    t.setRows(grid.subList(1, grid.size()));
                    t.setStats(true);
                    tables.add(t);
                    continue;
                }
            }

            // normalizuj délky řádků
            List<String> headers = new ArrayList<>(mergedHeaders);
            int cols = headers.size();
            List<List<String>> rows = new ArrayList<>();
            for (int r = 1; r < grid.size(); r++) {
                List<String> row = grid.get(r);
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
            t.setTableName("Tabulka " + idx++);
            t.setDelimiter(delimiter);
            t.setStartLineIndex(bStart);
            t.setHeaderRowIndex(candidateHeader);
            t.setHeaders(headers);
            t.setNormalizedHeaders(headers.stream().map(HeaderNormalizer::normalize).toList());
            t.setRows(rows);
            t.setStats(false);
            tables.add(t);
        }

        // fallback: celý text jako „jedna tabulka“
        if (tables.isEmpty() && text != null && !text.isBlank()) {
            String delimiter = detectDelimiter(text, preferredDelimiter);
            String[] ls = text.split("\\r?\\n", -1);
            List<List<String>> grid = new ArrayList<>();
            for (String l : ls) {
                if (l.trim().isEmpty()) continue;
                grid.add(Arrays.stream(smartSplit(l, delimiter)).map(s -> s == null ? "" : s.trim()).toList());
            }
            if (!grid.isEmpty()) {
                List<String> headers = new ArrayList<>(grid.get(0));
                List<List<String>> rows = grid.size() > 1 ? grid.subList(1, grid.size()) : List.of();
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
        if (preferred != null && !preferred.isBlank()) return preferred;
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

    private static int count(String s, char c) { int cnt=0; for (char ch : s.toCharArray()) if (ch == c) cnt++; return cnt; }

    // Smart split: explicitní delimiter, jinak tab nebo 2+ mezery, fallback 1 mezera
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
        for (String s : arr) if (s != null && !s.trim().isEmpty()) n++;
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
            if (low.length() <= 6 && low.matches("^[a-zµμ°/%\\-\\\\/]+$")) unitCount++; // mV, °C, kDa, …
            else if (low.contains("%") || low.contains("°") || low.contains("/")) unitCount++;
        }
        return nonEmpty > 0 && unitCount >= Math.max(1, Math.round(nonEmpty * 0.5f));
    }

    private static boolean isStatsRow(List<String> row) {
        if (row == null || row.isEmpty()) return false;
        String first = row.get(0);
        return first != null && STATS_ROW.matcher(first.trim()).find();
    }
}