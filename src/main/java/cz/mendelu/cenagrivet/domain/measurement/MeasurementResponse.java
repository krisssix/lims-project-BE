package  cz.mendelu.cenagrivet.domain.measurement;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class MeasurementResponse {
    private Long id;
    private Double value;
    private String type;
    private String unit;
    private Instant timestamp;
    private Long boardCardId;

    public MeasurementResponse(Measurement m) {
        this.id = m.getId();
        this.value = m.getValue();
        this.type = m.getType();
        this.unit = m.getUnit();
        this.timestamp = m.getTimestamp();
        this.boardCardId = (m.getBoardCard() != null ? m.getBoardCard().getId() : null);
    }
}