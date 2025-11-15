package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import lombok.Getter;
import lombok.Setter;

import java.util.Collections;
import java.util.List;

/**
 * Tabulární data + detekovaná metadata.
 */
public class TabularGrid {

    @Getter
    private final List<List<String>> rows;

    @Getter
    private String delimiter;

    @Getter @Setter
    private int headerRowIndex = 0;

    @Getter @Setter
    private List<String> headersRaw = List.of();

    @Getter @Setter
    private List<String> headersNormalized = List.of();

    @Getter @Setter
    private List<ColumnProfile> columnProfiles = List.of();

    @Getter @Setter
    private RepeatSetInfo repeatInfo;

    @Getter @Setter
    private List<String> warnings = List.of();


    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /** Plnohodnotný konstruktor */
    public TabularGrid(List<List<String>> rows, String delimiter, List<String> warnings) {
        this.rows = rows == null ? List.of() : rows;
        this.delimiter = delimiter == null ? "," : delimiter;
        this.warnings = warnings == null ? List.of() : warnings;
    }

    /** Konstruktor používaný v analyze() */
    public TabularGrid(List<List<String>> rows) {
        this(rows, ",", List.of());
    }

    /** Empty instance */
    public static TabularGrid empty() {
        TabularGrid g = new TabularGrid(List.of(), ",", List.of("Empty input"));
        return g;
    }

    // -------------------------------------------------------------------------
    // Utility
    // -------------------------------------------------------------------------

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    public int size() {
        return rows.size();
    }

    public List<String> get(int index) {
        return rows.get(index);
    }

    public List<List<String>> getRows() {
        return Collections.unmodifiableList(rows);
    }
}
