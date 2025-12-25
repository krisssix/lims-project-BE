package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeriesRequest;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasuredValueRequest;
import lombok.Data;

import java.util.List;

@Data
public class MeasurementUpdateRequest {
    private Double value;
    private String type;
    private String unit;
    private Long timestamp;

    private Long templateId;
    private String groupId;
    private String note;

    private String measuredByUsername;
    private List<MeasuredValueRequest> values;
    private List<MeasurementSeriesRequest> series;

    private String status; // "DRAFT" or "PUBLISHED"

    private Long zenodoRecordId; // Zenodo record ID for versioning
    private String zenodoDoi; // DOI from Zenodo
}