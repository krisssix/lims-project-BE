package cz.mendelu.cenagrivet.domain.reservation.device;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceCreateRequest {

    @NotEmpty
    @Size(min = 2, max = 64)
    @Pattern(regexp = "^[A-Za-z0-9_]+$")
    private String code;

    @NotEmpty
    @Size(min = 3, max = 255)
    private String name;

    @Size(max = 64)
    private String color;
}