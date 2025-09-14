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

    public boolean isEmpty() {
        return title == null &&
                startTime == null &&
                endTime == null &&
                deviceCode == null &&
                username == null &&
                note == null;
    }
}