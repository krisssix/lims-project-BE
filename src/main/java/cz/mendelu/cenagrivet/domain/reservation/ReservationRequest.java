package cz.mendelu.cenagrivet.domain.reservation;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReservationRequest {
    @NotEmpty
    private String title;

    @NotNull
    private Long startTime;

    @NotNull
    private Long endTime;

    @NotNull
    private Long projectId;

    @NotEmpty
    private String deviceCode;

    @NotEmpty
    private String username;

    private String note;

    // Optional: recurrence configuration for creating repeated events
    private RecurrenceRequest recurrence;

    // If true, create reservation even if there's a conflict
    private boolean force = false;

    public boolean isForce() {
        return force;
    }
}