package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.measurement.value.MeasuredValueRequest;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasurementValue;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Measurement REST controller.
 * Supports multi-record session via MeasurementValue.recordIndex.
 * Existing clients that do not send recordIndex will default to 1 (handled in service).
 */
@RestController
@RequestMapping("/measurements")
@CrossOrigin(origins = "http://localhost:3000")
public class MeasurementController {

    private final MeasurementService service;

    public MeasurementController(MeasurementService service) {
        this.service = service;
    }

    /* ---------------- CREATE ---------------- */

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<MeasurementResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody MeasurementRequest req,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Measurement m = new Measurement();
        m.setValue(req.getValue());
        m.setType(req.getType());
        m.setUnit(req.getUnit());
        m.setTimestamp(Instant.ofEpochMilli(req.getTimestamp()));
        m.setNote(req.getNote());
        m.setMeasuredByUsername(req.getMeasuredByUsername());

        // prefer Keycloak principal over raw request if present
        if (jwt != null) {
            String username = jwt.getClaim("preferred_username");
            if (username != null && !username.isBlank()) {
                m.setMeasuredByUsername(username);
            }
        }

        if (req.getBoardCardId() != null) {
            cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard bc =
                    new cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard();
            bc.setId(req.getBoardCardId());
            m.setBoardCard(bc);
        }

        if (req.getValues() != null && !req.getValues().isEmpty()) {
            List<MeasurementValue> values = new ArrayList<>();
            for (MeasuredValueRequest v : req.getValues()) {
                MeasurementValue mv = new MeasurementValue();
                mv.setOrderIndex(v.getOrderIndex() != null ? v.getOrderIndex() : 0);
                mv.setRecordIndex(v.getRecordIndex() != null ? v.getRecordIndex() : 1); // NEW
                mv.setName(v.getName());
                mv.setType(v.getType());
                mv.setNumberValue(v.getNumberValue());
                mv.setTextValue(v.getTextValue());
                mv.setBoolValue(v.getBoolValue());
                mv.setDateValue(v.getDateValue());
                mv.setFileUrl(v.getFileUrl());
                mv.setMeasurement(m);
                values.add(mv);
            }
            m.setValues(values);

            Double firstNumeric = values.stream()
                    .map(MeasurementValue::getNumberValue)
                    .filter(v -> v != null && !v.isNaN() && !v.isInfinite())
                    .findFirst()
                    .orElse(null);
            if (firstNumeric != null) {
                m.setValue(firstNumeric);
            }
        }

        Measurement saved = service.save(projectId, m);
        return ObjectResponse.of(saved, MeasurementResponse::new);
    }

    /* ---------------- UPDATE ---------------- */

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<MeasurementResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody MeasurementUpdateRequest req
    ) {
        Measurement updated = service.update(id, req);
        return ObjectResponse.of(updated, MeasurementResponse::new);
    }

    /* ---------------- READ LIST ---------------- */

    @GetMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<MeasurementResponse> listAll(@PathVariable Long projectId) {
        List<MeasurementResponse> resp = service.listAll(projectId).stream()
                .map(MeasurementResponse::new)
                .toList();
        return new ArrayResponse<>(resp, resp.size());
    }

    @GetMapping("/project/{projectId}/card/{cardId}")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<MeasurementResponse> listByCard(
            @PathVariable Long projectId,
            @PathVariable Long cardId
    ) {
        List<MeasurementResponse> resp = service.listByCard(projectId, cardId).stream()
                .map(MeasurementResponse::new)
                .collect(Collectors.toList());
        return new ArrayResponse<>(resp, resp.size());
    }

    /* ---------------- READ ONE ---------------- */

    @GetMapping("/project/{projectId}/{measurementId}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<MeasurementResponse> getOne(
            @PathVariable Long projectId,
            @PathVariable Long measurementId
    ) {
        Measurement m = service.getOne(projectId, measurementId)
                .orElseThrow(NotFoundException::new);
        return ObjectResponse.of(m, MeasurementResponse::new);
    }

    /* ---------------- DELETE ---------------- */

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}