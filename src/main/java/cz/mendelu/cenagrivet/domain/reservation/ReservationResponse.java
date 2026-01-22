package cz.mendelu.cenagrivet.domain.reservation;

import cz.mendelu.cenagrivet.domain.reservation.Reservation;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ReservationResponse {
    private Long id;
    private String title;
    private String deviceCode;
    private Long startTime;
    private Long endTime;
    private String username; // owner
    private Long projectId;
    private String note;
    private String seriesId; // null if single event, UUID if part of a series
    private Long createdAt;

    public ReservationResponse(Reservation r) {
        this.id = r.getId();
        this.title = r.getTitle();
        this.deviceCode = r.getDevice().getCode();
        this.startTime = r.getStartTime();
        this.endTime = r.getEndTime();
        this.username = r.getOwner() != null ? r.getOwner().getUsername() : null;
        this.projectId = r.getProject().getId();
        this.note = r.getNote();
        this.seriesId = r.getSeriesId();
        this.createdAt = r.getCreatedAt();
    }
}