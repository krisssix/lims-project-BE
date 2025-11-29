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

    //@PostMapping("/project/{projectId}")
    //@ResponseStatus(HttpStatus.CREATED)
    //public ObjectResponse<MeasurementTemplateResponse> create(
    //        @PathVariable Long projectId,
    //        @Valid @RequestBody MeasurementTemplateRequest req
    //) {
    //    MeasurementTemplate saved = service.create(projectId, req);
    //    return ObjectResponse.of(saved, MeasurementTemplateResponse::new);
    //}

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

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<MeasurementTemplateResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody MeasurementTemplateRequest req
    ) {
        System.out.println("=== INCOMING VALUES ===");
        if (req.getValues() != null) {
            for (MeasuredValueRequest v : req.getValues()) {
                System.out.println("  name=" + v.getName() +
                        ", blockIndex=" + v. getBlockIndex() +
                        ", recordIndex=" + v.getRecordIndex() +
                        ", orderIndex=" + v. getOrderIndex());
            }
        }
        System.out.println("### HIT MeasurementTemplateController.create(" + projectId + ") ###");
        MeasurementTemplate saved = service.create(projectId, req);
        return ObjectResponse.of(saved, MeasurementTemplateResponse::new);
    }
}