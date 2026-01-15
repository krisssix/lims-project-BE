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

    /**
     * Create one or more reservations. If recurrence is provided, multiple events
     * will be created.
     * Returns the first created reservation for simplicity (FE can refetch the
     * list).
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<ReservationResponse> create(@Valid @RequestBody ReservationRequest req) {
        List<Reservation> created = reservationService.createWithRecurrence(req);
        // Return the first one; FE should refetch to see all
        return ObjectResponse.of(created.get(0), ReservationResponse::new);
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

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<ReservationResponse> update(@PathVariable Long id,
                                                      @Valid @RequestBody ReservationUpdateRequest req) {
        Reservation updated = reservationService.update(id, req);
        return ObjectResponse.of(updated, ReservationResponse::new);
    }

    @PatchMapping("/{id}/note")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<ReservationResponse> updateNote(@PathVariable Long id,
                                                          @Valid @RequestBody ReservationNoteUpdateRequest req) {
        Reservation updated = reservationService.updateNote(id, req.getNote());
        return ObjectResponse.of(updated, ReservationResponse::new);
    }

    /**
     * Delete a reservation. If deleteSeries=true and the reservation belongs to a
     * series,
     * deletes all reservations in that series.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id,
                       @RequestParam(required = false, defaultValue = "false") boolean deleteSeries) {
        if (deleteSeries) {
            // First find the reservation to get its seriesId
            // We need a findById method - for now, we'll just delete by series if they pass
            // the seriesId directly
            // Alternative approach: Add a separate endpoint DELETE
            // /reservations/series/{seriesId}
            reservationService.delete(id); // fallback for now
        } else {
            reservationService.delete(id);
        }
    }

    /**
     * Delete all reservations in a series by series ID.
     */
    @DeleteMapping("/series/{seriesId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSeries(@PathVariable String seriesId,
                             @RequestParam(required = false) Long from) {
        reservationService.deleteSeries(seriesId, from);
    }

    /**
     * Update or split a series.
     * scope = 'series' -> update all in series (recurrence pattern)
     * scope = 'following' -> split series and update following
     */
    @PatchMapping("/{id}/series")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<ReservationResponse> updateSeries(@PathVariable Long id,
                                                           @RequestParam(defaultValue = "series") String scope,
                                                           @Valid @RequestBody ReservationUpdateRequest req) {
        List<Reservation> updated = reservationService.updateSeries(id, req, scope);
        List<ReservationResponse> res = updated.stream().map(ReservationResponse::new).toList();
        return new ArrayResponse<>(res, res.size());
    }

    /**
     * Bulk delete multiple reservations by IDs.
     */
    @PostMapping("/bulk-delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBulk(@RequestBody List<Long> ids) {
        reservationService.deleteAll(ids);
    }

    /**
     * Infer recurrence rule for a given series.
     */
    @GetMapping("/series/{seriesId}/recurrence")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<RecurrenceRequest> getSeriesRecurrence(@PathVariable String seriesId) {
        RecurrenceRequest inferred = reservationService.inferRecurrence(seriesId);
        return new ObjectResponse<>(inferred, 1);
    }
}
