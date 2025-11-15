package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class RepeatSetInfo {
    private boolean detected;
    private String orientation; // "HORIZONTAL" | "VERTICAL"
    private int replicateCount;
    private Map<String, List<Integer>> baseFieldToColumns;
}