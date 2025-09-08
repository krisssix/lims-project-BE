package cz.mendelu.cenagrivet.domain.reservation;

import cz.mendelu.cenagrivet.domain.reservation.device.DeviceResponse;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/reservations")
@CrossOrigin(origins = "http://localhost:3000")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }


    @GetMapping("/devices")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<DeviceResponse> devices() {
        List<DeviceResponse> items = reservationService.listDevices().stream().map(DeviceResponse::new).toList();
        return new ArrayResponse<>(items, items.size());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<ReservationResponse> create(@Valid @RequestBody ReservationRequest req) {
        Reservation r = reservationService.buildAndValidate(
                req.getTitle(),
                req.getStartTime(),
                req.getEndTime(),
                req.getProjectId(),
                req.getDeviceCode(),
                req.getUsername(),
                req.getNote()
        );
        Reservation saved = reservationService.create(r);
        return ObjectResponse.of(saved, ReservationResponse::new);
    }

    @GetMapping("/by-project/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<ReservationResponse> listByProjectAndInterval(@PathVariable Long projectId,
                                                                       @RequestParam Long from,
                                                                       @RequestParam Long to,
                                                                       @RequestParam(required = false) String deviceCodes) {
        List<String> codes = (deviceCodes == null || deviceCodes.isBlank())
                ? List.of()
                : Arrays.stream(deviceCodes.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        List<ReservationResponse> list = reservationService
                .list(projectId, from, to, codes)
                .stream()
                .map(ReservationResponse::new)
                .toList();
        return new ArrayResponse<>(list, list.size());
    }

    // NOVÉ: obecný update času/zařízení – pokud u vás již existuje, ponechte vaši verzi
    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<ReservationResponse> update(@PathVariable Long id,
                                                      @Valid @RequestBody ReservationUpdateRequest req) {
        Reservation updated = reservationService.update(id, req.getStartTime(), req.getEndTime(), req.getDeviceCode());
        return ObjectResponse.of(updated, ReservationResponse::new);
    }

    @PatchMapping("/{id}/note")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<ReservationResponse> updateNote(@PathVariable Long id,
                                                          @Valid @RequestBody ReservationNoteUpdateRequest req) {
        Reservation updated = reservationService.updateNote(id, req.getNote());
        return ObjectResponse.of(updated, ReservationResponse::new);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        reservationService.delete(id);
    }
}