package cz.mendelu.cenagrivet.domain.integration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * Request pro batch import více měření najednou.
 * 
 * <p>
 * Vhodné pro přístroje generující více měření současně
 * (destičkový reader, automatický sampler atd.).
 * </p>
 */
@Data
public class BatchIngestRequest {

    /**
     * Seznam měření k importu.
     */
    @NotEmpty(message = "At least one measurement is required")
    @Valid
    private List<DeviceIngestRequest> measurements;
}
