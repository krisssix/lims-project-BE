package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import java.util.Locale;
import java.util.regex.Pattern;

public final class TypeInfer {
    private static final Pattern INT = Pattern.compile("^[+-]?\\d+$");
    private static final Pattern FLOAT = Pattern.compile("^[+-]?(\\d+([\\.,]\\d+)?|[\\.,]\\d+)$");
    private static final Pattern DATE_ISO = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}(?:[ T]\\d{2}:\\d{2}(?::\\d{2})?)?$");
    private static final Pattern DATE_CZ = Pattern.compile("^\\d{1,2}\\.\\d{1,2}\\.\\s*\\d{4}$");
    private TypeInfer(){}

    public static boolean looksInt(String s){ return s != null && INT.matcher(s.trim()).matches(); }
    public static boolean looksFloat(String s){ if (s==null) return false; String t=s.trim(); return FLOAT.matcher(t).matches() && !looksInt(t); }
    public static boolean looksBool(String s){
        if (s==null) return false;
        String v=s.trim().toLowerCase(Locale.ROOT);
        return v.matches("^(true|false|1|0|yes|no|y|n|ano|ne|t|f)$");
    }
    public static boolean looksDate(String s){
        if (s==null) return false;
        String v=s.trim();
        if (DATE_ISO.matcher(v).matches() || DATE_CZ.matcher(v).matches()) return true;
        int sep=0; for(char c: v.toCharArray()) if (c=='-'||c=='/'||c=='.') sep++;
        return sep>=2 && v.chars().anyMatch(Character::isDigit);
    }
    public static boolean looksFile(String s){
        if (s==null) return false;
        String v=s.trim().toLowerCase(Locale.ROOT);
        return v.matches(".*\\.(png|jpg|jpeg|tif|tiff|gif|csv|tsv|txt|pdf|xlsx)$") || v.matches("^(https?|s3|file)://.+");
    }

    public static ColumnType inferForColumn(String[] samples) {
        int n=0, ints=0,floats=0,bools=0,dates=0,files=0;
        for(String s: samples){
            if (s==null || s.trim().isEmpty()) continue;
            n++;
            if (looksInt(s)) { ints++; continue; }
            if (looksFloat(s)) { floats++; continue; }
            if (looksBool(s)) { bools++; continue; }
            if (looksDate(s)) { dates++; continue; }
            if (looksFile(s)) { files++; continue; }
        }
        if (n==0) return ColumnType.TEXT;
        if (files>0 && files >= n*0.6) return ColumnType.FILE;
        if (dates>0 && dates >= n*0.6) return ColumnType.DATE;
        if (ints+floats>0 && (ints+floats) >= n*0.6) return floats>0? ColumnType.FLOAT : ColumnType.INT;
        if (bools>0 && bools >= n*0.6) return ColumnType.BOOL;
        return ColumnType.TEXT;
    }
}