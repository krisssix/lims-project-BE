package cz.mendelu.cenagrivet.domain.measurement.template;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class TemplateBlockRequest {

    @NotNull
    private Integer blockIndex;

    private String kind; // "table" | "stats" | "series" | "kv" – nepovinné, bez @NotNull

    @NotEmpty
    private String title;

    @NotEmpty
    @Valid
    private List<TemplateFieldRequest> fields;
}