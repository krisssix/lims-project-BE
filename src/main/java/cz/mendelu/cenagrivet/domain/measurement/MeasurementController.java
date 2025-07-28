package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.measurement.MeasurementRequest;
import cz.mendelu.cenagrivet.domain.measurement.MeasurementResponse;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/measurements")
@CrossOrigin(origins = "http://localhost:3000")
public class MeasurementController {
    private final MeasurementService service;
    public MeasurementController(MeasurementService service) {
        this.service = service;
    }

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<MeasurementResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody MeasurementRequest req
    ) {
        Measurement m = new Measurement();
        m.setValue(req.getValue());
        m.setType(req.getType());
        m.setUnit(req.getUnit());
        m.setTimestamp(Instant.ofEpochMilli(req.getTimestamp()));


        if (req.getBoardCardId() != null) {
            BoardCard bc = new BoardCard();
            bc.setId(req.getBoardCardId());
            m.setBoardCard(bc);
        }

        Measurement saved = service.save(projectId, m);
        return ObjectResponse.of(saved, MeasurementResponse::new);
    }

    @GetMapping("/project/{projectId}")
    public ArrayResponse<MeasurementResponse> listAll(@PathVariable Long projectId) {
        List<MeasurementResponse> resp = service.listAll(projectId).stream()
                .map(MeasurementResponse::new)
                .toList();
        return new ArrayResponse<>(resp, resp.size());
    }

    /** Seznam měření pro konkrétní kartu */
    @GetMapping("/project/{projectId}/card/{cardId}")
    public ArrayResponse<MeasurementResponse> listByCard(
            @PathVariable Long projectId,
            @PathVariable Long cardId
    ) {
        List<MeasurementResponse> resp = service.listByCard(projectId, cardId).stream()
                .map(MeasurementResponse::new)
                .collect(Collectors.toList());
        return new ArrayResponse<>(resp, resp.size());
    }

    /** Jedno měření */
    @GetMapping("/project/{projectId}/{measurementId}")
    public ObjectResponse<MeasurementResponse> getOne(
            @PathVariable Long projectId,
            @PathVariable Long measurementId
    ) {
        Measurement m = service.getOne(projectId, measurementId)
                .orElseThrow(NotFoundException::new);
        return ObjectResponse.of(m, MeasurementResponse::new);
    }
}
