package cz.mendelu.cenagrivet.domain.reservation.device;

import lombok.Data;

@Data
public class DeviceResponse {
    private Long id;
    private String code;
    private String name;
    private String color;
    private Boolean active;

    public DeviceResponse(Device d) {
        this.id = d.getId();
        this.code = d.getCode();
        this.name = d.getName();
        this.color = d.getColor();
        this.active = d.getActive();
    }
}