package cz.mendelu.cenagrivet.domain.reservation.device;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceUpdateRequest {
    @Size(min = 3, max = 255)
    private String name;

    @Size(max = 64)
    private String color;

    private Boolean active;
}