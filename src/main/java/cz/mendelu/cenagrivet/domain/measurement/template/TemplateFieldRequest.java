package cz.mendelu.cenagrivet.domain.measurement.template;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TemplateFieldRequest {
    @NotNull
    private Integer orderIndex;
    @NotEmpty
    private String type;
    @NotNull
    private Boolean required;
    @NotEmpty
    private String name;

    private Integer blockIndex;

    private String blockTitle;
}