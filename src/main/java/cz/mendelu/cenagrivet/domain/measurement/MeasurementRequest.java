package cz.mendelu.cenagrivet.domain.measurement;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MeasurementRequest {
    @NotNull
    private Double value;

    @NotNull
    private String type;

    @NotNull
    private String unit;

    @NotNull
    private Long timestamp;


    /** může být null */
    private Long boardCardId;
}