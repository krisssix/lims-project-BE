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
}