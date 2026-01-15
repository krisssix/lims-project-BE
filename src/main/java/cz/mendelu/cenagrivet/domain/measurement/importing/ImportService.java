package cz.mendelu.cenagrivet.domain.measurement.importing;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.mendelu.cenagrivet.domain.measurement.importing.dto.TemplateSuggestionResponse;
import cz.mendelu.cenagrivet.domain.measurement.importing.dto.*;
import cz.mendelu.cenagrivet.domain.measurement.importing.parser.*;
import cz.mendelu.cenagrivet.domain.measurement.importing.util.HeaderNormalizer;
import cz.mendelu.cenagrivet.domain.measurement.importing.util.SummaryRowDetector;
import cz.mendelu.cenagrivet.domain.measurement.importsession.*;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateRepository;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ImportService {

    private final MeasurementImportSessionRepository sessionRepo;
    private final MeasurementTemplateRepository templateRepo;
    private final ProjectService projectService;
    private final ColumnMappingService columnMappingService;
    private final ObjectMapper mapper = new ObjectMapper();

    public ImportService(MeasurementImportSessionRepository sessionRepo,
            MeasurementTemplateRepository templateRepo,
            ProjectService projectService,
            ColumnMappingService columnMappingService) {
        this.sessionRepo = sessionRepo;
        this.templateRepo = templateRepo;
        this.projectService = projectService;
        this.columnMappingService = columnMappingService;
    }

    @Transactional
    public ImportPreviewResponse start(Long projectId, ImportStartRequest req) {
        projectService.getProjectById(projectId).orElseThrow(NotFoundException::new);

        UniversalParser parser = new UniversalParser();
        List<ParsedTable> parsed = parser.parse(req);
        if (parsed.isEmpty()) {
            ImportPreviewResponse empty = new ImportPreviewResponse();
            empty.setSessionId(null);
            empty.setRawHeaders(List.of());
            empty.setNormalizedHeaders(List.of());
            empty.setSampleRows(List.of());
            empty.setSummaryRowIndexes(List.of());
            empty.setState(SessionState.PREVIEW_READY.name());
            empty.setTables(List.of());
            return empty;
        }

        ParsedTable t0 = parsed.get(0);

        MeasurementImportSession session = new MeasurementImportSession();
        session.setProject(projectService.getProjectById(projectId).orElseThrow());
        session.setState(SessionState.PREVIEW_READY);
        session.setSourceType(req.getSourceType());
        session.setRawHeadersJson(writeJson(t0.getHeaders()));
        session.setNormalizedHeadersJson(writeJson(t0.getNormalizedHeaders()));

        int rowIdx = 0;
        for (List<String> row : t0.getRows()) {
            MeasurementImportSessionLine line = new MeasurementImportSessionLine();
            line.setSession(session);
            line.setRowIndex(rowIdx++);
            line.setRawRowJson(writeJson(row));
            String first = row.isEmpty() ? null : row.get(0);
            line.setClassifiedType(SummaryRowDetector.isSummary(first) ? "SUMMARY" : "NORMAL");
            session.getLines().add(line);
        }
        session = sessionRepo.save(session);

        ImportPreviewResponse resp = new ImportPreviewResponse();
        resp.setSessionId(session.getId());
        resp.setRawHeaders(t0.getHeaders());
        resp.setNormalizedHeaders(t0.getNormalizedHeaders());
        resp.setSampleRows(buildSamples(t0.getHeaders(), t0.getRows()));
        resp.setSummaryRowIndexes(session.getLines().stream()
                .filter(l -> "SUMMARY".equals(l.getClassifiedType()))
                .map(MeasurementImportSessionLine::getRowIndex)
                .toList());
        resp.setState(session.getState().name());

        // Plný náhled pro všechny rozpoznané tabulky
        List<TablePreview> tp = new ArrayList<>();
        for (ParsedTable pt : parsed) {
            TablePreview pv = new TablePreview();
            pv.setTableName(pt.getTableName());
            pv.setHeaderRowIndex(pt.getHeaderRowIndex());
            pv.setRawHeaders(pt.getHeaders());
            pv.setNormalizedHeaders(pt.getNormalizedHeaders());
            pv.setSampleRows(buildSamples(pt.getHeaders(), pt.getRows()));
            pv.setColumns(inferColumns(pt));
            tp.add(pv);
        }
        resp.setTables(tp);

        List<MeasurementTemplate> templates = templateRepo.findByProject_IdOrderByNameAsc(projectId);
        if (!templates.isEmpty()) {
            resp.setSuggestedTemplateId(templates.get(0).getId());
        }
        return resp;
    }

    @Transactional
    public ImportCommitResponse applyMappingAndCommit(Long sessionId, ImportMappingRequest req) {
        MeasurementImportSession session = sessionRepo.findById(sessionId).orElseThrow(NotFoundException::new);
        if (session.getState() != SessionState.PREVIEW_READY && session.getState() != SessionState.MAPPED) {
            throw new IllegalStateException("Session not in preview/mapped state");
        }
        MeasurementTemplate template = templateRepo.findById(req.getTemplateId()).orElseThrow(NotFoundException::new);

        session.setTemplate(template);
        session.setMappingJson(writeJson(req.getMapping()));
        session.setState(SessionState.MAPPED);
        sessionRepo.save(session);

        int rows = req.getSelectedRowIndexes().size();

        session.setState(SessionState.COMMITTED);
        sessionRepo.save(session);

        // Uložení mapování pro budoucí importy (learning)
        // VALUE mappings: sloupec -> pole šablony
        if (req.getMapping() != null && !req.getMapping().isEmpty()) {
            columnMappingService.saveMappings(req.getTemplateId(), req.getMapping());
        }
        // SERIES mappings: blok -> typ série
        if (req.getSeriesMapping() != null && !req.getSeriesMapping().isEmpty()) {
            columnMappingService.saveSeriesMappings(req.getTemplateId(), req.getSeriesMapping());
        }

        ImportCommitResponse r = new ImportCommitResponse();
        r.setSessionId(session.getId());
        r.setPersistedMeasurements(rows);
        r.setPersistedValues(rows * template.getFields().size());
        r.setSkippedRows(session.getLines().size() - rows);
        r.setState(session.getState().name());
        return r;
    }

    public TemplateSuggestionResponse suggestTemplate(Long projectId, TemplateSuggestionRequest req) {
        projectService.getProjectById(projectId).orElseThrow(NotFoundException::new);

        ImportStartRequest tmp = new ImportStartRequest();
        tmp.setSourceType(req.getSourceType());
        tmp.setRawText(req.getRawText());
        tmp.setFileBase64(req.getFileBase64());
        tmp.setDelimiter(req.getDelimiter());

        UniversalParser parser = new UniversalParser();
        List<ParsedTable> parsed = parser.parse(tmp);
        if (parsed.isEmpty()) {
            TemplateSuggestionResponse out = new TemplateSuggestionResponse();
            out.setTableName(null);
            out.setTemplateName("Šablona");
            out.setDeviceCode(null);
            out.setFields(List.of());
            out.setSuggestedMapping(Map.of());
            return out;
        }
        int idx = Optional.ofNullable(req.getTableIndex()).orElse(0);
        if (idx < 0 || idx >= parsed.size())
            idx = 0;
        ParsedTable t = parsed.get(idx);

        List<TemplateSuggestionResponse.TemplateField> fields = new ArrayList<>();
        Map<String, String> mapping = new LinkedHashMap<>();

        int rowCount = t.getRows().size();
        for (int c = 0; c < t.getHeaders().size(); c++) {
            final int col = c; // <<-- fix: make effectively-final for lambda usage
            String header = t.getHeaders().get(col);
            String normalized = t.getNormalizedHeaders().get(col);
            String[] samples = t.getRows().stream()
                    .map(r -> col < r.size() ? r.get(col) : "")
                    .filter(Objects::nonNull)
                    .limit(64)
                    .toArray(String[]::new);

            ColumnType inferred = TypeInfer.inferForColumn(samples);
            int nonEmpty = (int) Arrays.stream(samples).filter(s -> s != null && !s.trim().isEmpty()).count();
            boolean required = rowCount > 0 && nonEmpty >= Math.max(1, Math.round(rowCount * 0.8f));

            TemplateSuggestionResponse.TemplateField f = new TemplateSuggestionResponse.TemplateField();
            f.setOrderIndex(col + 1);
            f.setType(inferred.wire());
            f.setRequired(required);
            f.setName(saneFieldName(header, normalized, col));
            fields.add(f);

            mapping.put(normalized, f.getName());
        }

        TemplateSuggestionResponse out = new TemplateSuggestionResponse();
        out.setTableName(t.getTableName());
        out.setTemplateName(deriveTemplateName(t.getTableName()));
        out.setDeviceCode(deriveDeviceCodeMaybe(t.getTableName(), t.getHeaders()));
        out.setFields(fields);
        out.setSuggestedMapping(mapping);
        return out;
    }

    private static String deriveTemplateName(String tableName) {
        if (tableName == null || tableName.isBlank())
            return "Šablona";
        String s = tableName.trim();
        if (s.length() > 64)
            s = s.substring(0, 64);
        return s;
    }

    private static String deriveDeviceCodeMaybe(String tableName, List<String> headers) {
        String probe = (tableName == null ? "" : tableName) + " " + String.join(" ", headers);
        var m2 = java.util.regex.Pattern.compile("\\bM\\d{1,3}\\b", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(probe);
        if (m2.find())
            return m2.group().toUpperCase(Locale.ROOT);
        return null;
    }

    private static List<Map<String, String>> buildSamples(List<String> headers, List<List<String>> rows) {
        List<Map<String, String>> sample = new ArrayList<>();
        int limit = Math.min(10, rows.size());
        for (int i = 0; i < limit; i++) {
            List<String> row = rows.get(i);
            Map<String, String> m = new LinkedHashMap<>();
            for (int c = 0; c < headers.size(); c++) {
                String key = headers.get(c);
                String val = c < row.size() ? Optional.ofNullable(row.get(c)).orElse("") : "";
                m.put(key, val);
            }
            sample.add(m);
        }
        return sample;
    }

    private List<ColumnPreview> inferColumns(ParsedTable t) {
        List<ColumnPreview> out = new ArrayList<>();
        for (int c = 0; c < t.getHeaders().size(); c++) {
            final int col = c; // <<-- fix here too
            String[] samples = t.getRows().stream()
                    .map(r -> col < r.size() ? r.get(col) : "")
                    .filter(Objects::nonNull)
                    .limit(128)
                    .toArray(String[]::new);

            ColumnType type = TypeInfer.inferForColumn(samples);

            int nonEmpty = (int) Arrays.stream(samples).filter(s -> s != null && !s.trim().isEmpty()).count();
            int distinct = (int) Arrays.stream(samples).filter(s -> s != null && !s.trim().isEmpty()).distinct()
                    .count();

            ColumnPreview colPreview = new ColumnPreview();
            colPreview.setIndex(col);
            colPreview.setHeader(t.getHeaders().get(col));
            colPreview.setNormalized(t.getNormalizedHeaders().get(col));
            colPreview.setInferredType(type.wire());
            colPreview.setNonEmptyCount(nonEmpty);
            colPreview.setDistinctCount(distinct);
            out.add(colPreview);
        }
        return out;
    }

    // FIX: chybějící pomocná metoda
    private static String saneFieldName(String header, String normalized, int idx) {
        // 1) primárně lidská hlavička; 2) fallback normalized; 3) fallback
        // "field_{idx+1}"
        String candidate = (header != null && !header.trim().isEmpty()) ? header.trim()
                : (normalized != null ? normalized.trim() : "");
        if (candidate.isBlank())
            candidate = "field_" + (idx + 1);

        // Normalizace na bezpečný název (písmena/čísla/underscore)
        candidate = HeaderNormalizer.normalize(candidate);

        // Nesmí začínat číslem
        if (!candidate.isEmpty() && Character.isDigit(candidate.charAt(0))) {
            candidate = "f_" + candidate;
        }

        // Max délka (pro UI stačí rozumný limit)
        if (candidate.length() > 64) {
            candidate = candidate.substring(0, 64);
        }

        // Konečný fallback
        if (candidate.isBlank()) {
            candidate = "field_" + (idx + 1);
        }
        return candidate;
    }

    private String writeJson(Object o) {
        try {
            return mapper.writeValueAsString(o);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}