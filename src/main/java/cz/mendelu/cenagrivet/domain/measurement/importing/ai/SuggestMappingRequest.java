package cz.mendelu.cenagrivet.domain.measurement.importing.ai;

import lombok.Data;
import java.util.List;

@Data
public class SuggestMappingRequest {
    private Long templateId;      // id šablony
    private List<String> headers; // hlavičky z importu
    private Double threshold;     // default 0.52
}