package cz.mendelu.cenagrivet.domain.measurement.importing.util;

public class HeaderNormalizer {
    public static String normalize(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        s = s.replaceAll("\\s+", "_");
        s = s.replaceAll("[^A-Za-z0-9_]", "_");
        s = s.replaceAll("_+", "_");
        return s.toLowerCase();
    }
}