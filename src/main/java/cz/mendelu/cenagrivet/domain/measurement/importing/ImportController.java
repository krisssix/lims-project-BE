package cz.mendelu.cenagrivet.domain.measurement.importing;

import cz.mendelu.cenagrivet.domain.measurement.importing.dto.*;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/measurement-import")
@CrossOrigin(origins = "http://localhost:3000")
public class ImportController {

    private final ImportService service;
    private final ColumnMappingService columnMappingService;

    public ImportController(ImportService service, ColumnMappingService columnMappingService) {
        this.service = service;
        this.columnMappingService = columnMappingService;
    }

    @PostMapping("/project/{projectId}/start")
    public ObjectResponse<ImportPreviewResponse> start(
            @PathVariable Long projectId,
            @RequestBody ImportStartRequest req) {
        return ObjectResponse.of(service.start(projectId, req), r -> r);
    }

    @PostMapping("/{sessionId}/commit")
    public ObjectResponse<ImportCommitResponse> commit(
            @PathVariable Long sessionId,
            @RequestBody ImportMappingRequest req) {
        return ObjectResponse.of(service.applyMappingAndCommit(sessionId, req), r -> r);
    }

    @PostMapping("/project/{projectId}/suggest-template")
    public ObjectResponse<TemplateSuggestionResponse> suggestTemplate(
            @PathVariable Long projectId,
            @RequestBody TemplateSuggestionRequest req) {
        return ObjectResponse.of(service.suggestTemplate(projectId, req), r -> r);
    }

    /**
     * Vrátí uložená mapování sloupců pro danou šablonu.
     *
     * <p>
     * Frontend může použít tento endpoint k automatickému předvyplnění
     * mapování při importu, pokud systém již zná dané sloupce z předchozích
     * importů.
     * </p>
     *
     * @param templateId ID šablony
     * @return Mapa: normalizovaný sloupec -> navržené mapování
     */
    @PostMapping("/template/{templateId}/suggest-mappings")
    public ObjectResponse<Map<String, ColumnMappingService.SuggestedMapping>> suggestMappings(
            @PathVariable Long templateId,
            @RequestBody MappingSuggestionRequest req) {
        return ObjectResponse.of(
                columnMappingService.suggestMappings(
                        templateId,
                        req.getHeaders(),
                        req.getTemplateFieldNames()),
                r -> r);
    }

    /**
     * Uloží mapování sloupců pro danou šablonu (learning).
     *
     * <p>
     * Tento endpoint umožňuje frontendu uložit mapování po úspěšném
     * importu měření bez nutnosti použít import session commit.
     * </p>
     *
     * @param templateId ID šablony
     * @param req        Mapování: header -> templateFieldName
     * @return Prázdný response při úspěchu
     */
    @PostMapping("/template/{templateId}/save-mappings")
    public ObjectResponse<String> saveMappings(
            @PathVariable Long templateId,
            @RequestBody SaveMappingsRequest req) {
        System.out.println("[save-mappings] templateId=" + templateId + ", mapping=" + req.getMapping());
        try {
            if (req.getMapping() != null && !req.getMapping().isEmpty()) {
                columnMappingService.saveMappings(templateId, req.getMapping());
            }
            if (req.getSeriesMapping() != null && !req.getSeriesMapping().isEmpty()) {
                columnMappingService.saveSeriesMappings(templateId, req.getSeriesMapping());
            }
            System.out.println("[save-mappings] SUCCESS for templateId=" + templateId);
            return ObjectResponse.of("OK", r -> r);
        } catch (Exception e) {
            System.out.println("[save-mappings] ERROR: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Získá všechna naučená mapování pro danou šablonu.
     */
    @GetMapping("/template/{templateId}/mappings")
    public ObjectResponse<List<ColumnMappingService.LearnedMappingDTO>> getAllMappings(
            @PathVariable Long templateId) {
        return ObjectResponse.of(columnMappingService.getAllMappings(templateId), r -> r);
    }

    /**
     * Smaže konkrétní naučené mapování.
     */
    @DeleteMapping("/mapping/{mappingId}")
    public ObjectResponse<String> deleteMapping(
            @PathVariable Long mappingId) {
        columnMappingService.deleteMapping(mappingId);
        return ObjectResponse.of("deleted", r -> r);
    }

    /**
     * DTO pro požadavek na návrh mapování.
     */
    @lombok.Data
    public static class MappingSuggestionRequest {
        private List<String> headers;
        private List<String> templateFieldNames;
    }

    /**
     * DTO pro ukládání mapování.
     */
    @lombok.Data
    public static class SaveMappingsRequest {
        private Map<String, String> mapping;
        private Map<String, String> seriesMapping;
    }
}