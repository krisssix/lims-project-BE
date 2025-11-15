package cz.mendelu.cenagrivet.domain.measurement.importing.dto;

import lombok.Data;

@Data
public class ImportStartRequest {
    private String sourceType; // text | csv | xlsx
    private String rawText;    // pokud text
    private String fileBase64; // pokud csv/xlsx
    private String delimiter;  // optional (auto)
    private String decimal;    // . nebo , (auto) – zatím nevyužito
    private Integer headerRowIndex; // default 0
}