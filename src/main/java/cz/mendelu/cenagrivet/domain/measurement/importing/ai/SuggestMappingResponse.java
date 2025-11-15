package cz.mendelu.cenagrivet.domain.measurement.importing.ai;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
public class SuggestMappingResponse {
    @Data
    @AllArgsConstructor
    public static class Match {
        private String header;
        private String fieldName;
        private double score;
    }

    private Map<String, String> mapping;   // header -> fieldName
    private List<Match> matches;           // pro UI (score)
    private String model;                  // použitý model / fallback info
}