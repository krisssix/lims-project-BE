package cz.mendelu.cenagrivet.domain.reservation;

import lombok.Data;

@Data
public class ReservationUpdateRequest {

    private String title;
    private Long startTime;
    private Long endTime;
    private String deviceCode;
    private String username;
    private String note;
    private Boolean force;
    private RecurrenceRequest recurrence;
    private Long projectId;

    public boolean isEmpty() {
        return title == null &&
                startTime == null &&
                endTime == null &&
                deviceCode == null &&
                username == null &&
                note == null &&
                recurrence == null &&
                projectId == null;
    }
}
