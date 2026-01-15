package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeriesResponse;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasuredValueResponse;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
public class MeasurementResponse {
        private Long id;
        private Double value;
        private String type;
        private String unit;
        private Long timestamp; // epoch ms - datum měření
        private Long createdAt; // epoch ms - datum vložení (může být null pro staré záznamy)
        private Long updatedAt; // epoch ms - datum změny (null pokud nebylo upraveno)
        private Long boardCardId;
        private String note;
        private String measuredByUsername;
        private List<MeasuredValueResponse> values;
        private List<MeasurementSeriesResponse> series;

        private Map<Integer, Long> blockCounts;
        private String status; // "DRAFT" or "PUBLISHED"
        private Long zenodoRecordId; // Zenodo record ID for versioning
        private String zenodoDoi; // DOI from Zenodo
        private String dataHash; // SHA-256 hash for data integrity

        public MeasurementResponse(Measurement m) {
                this.id = m.getId();
                this.value = m.getValue();
                this.type = m.getType();
                this.unit = m.getUnit();
                this.timestamp = m.getTimestamp() != null ? m.getTimestamp().toEpochMilli() : null;
                this.createdAt = m.getCreatedAt() != null ? m.getCreatedAt().toEpochMilli() : null;
                this.updatedAt = m.getUpdatedAt() != null ? m.getUpdatedAt().toEpochMilli() : null;
                this.boardCardId = (m.getBoardCard() != null ? m.getBoardCard().getId() : null);
                this.note = m.getNote();
                this.measuredByUsername = m.getMeasuredByUsername();
                this.values = m.getValues() == null
                                ? List.of()
                                : m.getValues().stream().map(MeasuredValueResponse::new).collect(Collectors.toList());
                this.series = m.getSeries() == null
                                ? List.of()
                                : m.getSeries().stream().map(MeasurementSeriesResponse::new)
                                                .collect(Collectors.toList());
                this.blockCounts = m.getValues() == null
                                ? Map.of()
                                : m.getValues().stream()
                                                .collect(Collectors.groupingBy(
                                                                v -> v.getBlockIndex() == null ? 1 : v.getBlockIndex(),
                                                                Collectors.counting()));
                this.status = m.getStatus() != null ? m.getStatus() : "PUBLISHED";
                this.zenodoRecordId = m.getZenodoRecordId();
                this.zenodoDoi = m.getZenodoDoi();
                this.dataHash = m.getDataHash();
        }
}