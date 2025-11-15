package cz.mendelu.cenagrivet.domain.measurement.importing;

import cz.mendelu.cenagrivet.domain.measurement.importing.dto.*;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/measurement-import")
@CrossOrigin(origins = "http://localhost:3000")
public class ImportController {

    private final ImportService service;

    public ImportController(ImportService service) {
        this.service = service;
    }

    @PostMapping("/project/{projectId}/start")
    public ObjectResponse<ImportPreviewResponse> start(
            @PathVariable Long projectId,
            @RequestBody ImportStartRequest req
    ) {
        return ObjectResponse.of(service.start(projectId, req), r -> r);
    }

    @PostMapping("/{sessionId}/commit")
    public ObjectResponse<ImportCommitResponse> commit(
            @PathVariable Long sessionId,
            @RequestBody ImportMappingRequest req
    ) {
        return ObjectResponse.of(service.applyMappingAndCommit(sessionId, req), r -> r);
    }

    @PostMapping("/project/{projectId}/suggest-template")
    public ObjectResponse<TemplateSuggestionResponse> suggestTemplate(
            @PathVariable Long projectId,
            @RequestBody TemplateSuggestionRequest req
    ) {
        return ObjectResponse.of(service.suggestTemplate(projectId, req), r -> r);
    }
}