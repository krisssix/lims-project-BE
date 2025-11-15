package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

public enum ColumnType {
    FLOAT("float"),
    INT("int"),
    BOOL("bool"),
    DATE("date"),
    TEXT("text"),
    FILE("file");

    private final String wire;
    ColumnType(String wire) { this.wire = wire; }
    public String wire() { return wire; }
    @Override public String toString() { return wire; }
}