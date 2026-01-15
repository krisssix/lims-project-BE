package cz.mendelu.cenagrivet.domain.measurement.template;

import cz.mendelu.cenagrivet.domain.measurement.value.MeasuredValueRequest;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/measurement-templates")
@CrossOrigin(origins = "http://localhost:3000")
public class MeasurementTemplateController {

    private final MeasurementTemplateService service;

    public MeasurementTemplateController(MeasurementTemplateService service) {
        this.service = service;
    }

    @GetMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<MeasurementTemplateResponse> listByProject(@PathVariable Long projectId) {
        List<MeasurementTemplateResponse> items = service.listByProject(projectId).stream()
                .map(MeasurementTemplateResponse::new)
                .toList();
        return new ArrayResponse<>(items, items.size());
    }

    // @PostMapping("/project/{projectId}")
    // @ResponseStatus(HttpStatus.CREATED)
    // public ObjectResponse<MeasurementTemplateResponse> create(
    // @PathVariable Long projectId,
    // @Valid @RequestBody MeasurementTemplateRequest req
    // ) {
    // MeasurementTemplate saved = service.create(projectId, req);
    // return ObjectResponse.of(saved, MeasurementTemplateResponse::new);
    // }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<MeasurementTemplateResponse> getOne(@PathVariable Long id) {
        MeasurementTemplate t = service.getOne(id);
        return ObjectResponse.of(t, MeasurementTemplateResponse::new);
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<MeasurementTemplateResponse> update(@PathVariable Long id,
            @Valid @RequestBody MeasurementTemplateRequest req) {
        MeasurementTemplate saved = service.update(id, req);
        return ObjectResponse.of(saved, MeasurementTemplateResponse::new);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/bulk-delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBulk(@RequestBody List<Long> ids) {
        service.deleteAll(ids);
    }

    @PostMapping("/status")
    @ResponseStatus(HttpStatus.OK)
    public BulkStatusUpdateResponse updateStatusBulk(@RequestBody BulkStatusUpdateRequest req) {
        return service.bulkUpdateStatus(req);
    }

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<MeasurementTemplateResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody MeasurementTemplateRequest req) {
        System.out.println("### HIT MeasurementTemplateController.create(" + projectId + ") ###");
        MeasurementTemplate saved = service.create(projectId, req);
        return ObjectResponse.of(saved, MeasurementTemplateResponse::new);
    }

    @PostMapping("/{id}/publish")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<MeasurementTemplateResponse> publish(@PathVariable Long id) {
        MeasurementTemplate updated = service.publish(id);
        return ObjectResponse.of(updated, MeasurementTemplateResponse::new);
    }

    @PostMapping("/{id}/deprecate")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<MeasurementTemplateResponse> deprecate(@PathVariable Long id) {
        MeasurementTemplate updated = service.deprecate(id);
        return ObjectResponse.of(updated, MeasurementTemplateResponse::new);
    }

    @PostMapping("/{id}/draft")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<MeasurementTemplateResponse> setDraft(@PathVariable Long id) {
        MeasurementTemplate updated = service.setDraft(id);
        return ObjectResponse.of(updated, MeasurementTemplateResponse::new);
    }

    @PostMapping("/{id}/create-version")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<MeasurementTemplateResponse> createVersion(
            @PathVariable Long id,
            @RequestParam String type) {
        boolean isMajor = "major".equalsIgnoreCase(type);
        MeasurementTemplate newVersion = service.createVersion(id, isMajor);
        return ObjectResponse.of(newVersion, MeasurementTemplateResponse::new);
    }

    @GetMapping("/{id}/versions")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<MeasurementTemplateResponse> getVersions(@PathVariable Long id) {
        List<MeasurementTemplateResponse> items = service.getVersions(id).stream()
                .map(MeasurementTemplateResponse::new)
                .toList();
        return new ArrayResponse<>(items, items.size());
    }

    @GetMapping("/{id}/check-drafts")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<MeasurementTemplateResponse> checkExistingDrafts(@PathVariable Long id) {
        List<MeasurementTemplate> drafts = service.findDraftsForTemplateFamily(id);
        List<MeasurementTemplateResponse> items = drafts.stream()
                .map(MeasurementTemplateResponse::new)
                .toList();
        return new ArrayResponse<>(items, items.size());
    }
}