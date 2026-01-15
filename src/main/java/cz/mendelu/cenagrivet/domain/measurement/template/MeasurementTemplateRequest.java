package cz.mendelu.cenagrivet.domain.measurement.template;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class MeasurementTemplateRequest {

    @NotEmpty
    private String name;

    @NotEmpty
    private String deviceCode;

    /**
     * Nový blokový formát – to, co ti posílá FE.
     * Musí být aspoň jeden blok, každý blok aspoň jedno pole.
     */
    @NotEmpty
    @Valid
    private List<TemplateBlockRequest> blocks;

    /**
     * Legacy flattened fields – kvůli starým importům / klientům.
     * Může být null – nové FE na to nespoléhá.
     */
    /**
     * Legacy flattened fields – kvůli starým importům / klientům.
     * Může být null – nové FE na to nespoléhá.
     */
    private List<TemplateFieldRequest> fields;

    private String changeDescription;
}