package cz.mendelu.cenagrivet.domain.measurement.importing.ai;

import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/measurement-import/ai")
@CrossOrigin(origins = "http://localhost:3000")
public class AiImportController {

    private final AiImportService service;

    public AiImportController(AiImportService service) {
        this.service = service;
    }

    @PostMapping("/suggest-mapping")
    public ObjectResponse<SuggestMappingResponse> suggestMapping(@RequestBody SuggestMappingRequest req) {
        return ObjectResponse.of(service.suggest(req), r -> r);
    }
}