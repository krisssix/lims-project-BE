package cz.mendelu.cenagrivet.domain.measurement.importing.util;

public class SummaryRowDetector {
    public static boolean isSummary(String firstCell) {
        if (firstCell == null) return false;
        String s = firstCell.trim().toLowerCase();
        return s.startsWith("mean") ||
                s.startsWith("std") ||
                s.startsWith("avg") ||
                s.startsWith("median");
    }
}