package cz.mendelu.cenagrivet.domain.reservation;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReservationUpdateRequest {
    @NotNull
    private Long startTime;

    @NotNull
    private Long endTime;

    @NotEmpty
    private String deviceCode;
}