package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;

@Data
public class ImportCommitResponse {
    private Long sessionId;
    private Integer persistedMeasurements;
    private Integer persistedValues;
    private Integer skippedRows;
    private String state;
}