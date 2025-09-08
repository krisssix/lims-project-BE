package cz.mendelu.cenagrivet.domain.reservation.device;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DeviceResponse {
    private Long id;
    private String code;
    private String name;
    private String color;

    public DeviceResponse(Device d) {
        this.id = d.getId();
        this.code = d.getCode();
        this.name = d.getName();
        this.color = d.getColor();
    }
}