package  cz.mendelu.cenagrivet.domain.measurement;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
public class MeasurementResponse {
    private Long id;
    private Double value;
    private String type;
    private String unit;
    private Long timestamp;
    private Long boardCardId;

    private List<MeasuredValueResponse> values;

    public MeasurementResponse(Measurement m) {
        this.id = m.getId();
        this.value = m.getValue();
        this.type = m.getType();
        this.unit = m.getUnit();
        this.timestamp = m.getTimestamp();
        this.boardCardId = (m.getBoardCard() != null ? m.getBoardCard().getId() : null);
        this.values = m.getValues() == null ? List.of()
                : m.getValues().stream().map(MeasuredValueResponse::new).collect(Collectors.toList());
    }
}