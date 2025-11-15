package cz.mendelu.cenagrivet.domain.measurement.importing.parser;

import java.util.ArrayList;
import java.util.List;

public class ParsedTable {
    private String tableName;
    private List<String> headers = new ArrayList<>();
    private List<String> normalizedHeaders = new ArrayList<>();
    private List<List<String>> rows = new ArrayList<>();
    private int headerRowIndex;
    private int startLineIndex;
    private String delimiter;
    private boolean stats;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }
    public List<String> getHeaders() { return headers; }
    public void setHeaders(List<String> headers) { this.headers = headers; }
    public List<String> getNormalizedHeaders() { return normalizedHeaders; }
    public void setNormalizedHeaders(List<String> normalizedHeaders) { this.normalizedHeaders = normalizedHeaders; }
    public List<List<String>> getRows() { return rows; }
    public void setRows(List<List<String>> rows) { this.rows = rows; }
    public int getHeaderRowIndex() { return headerRowIndex; }
    public void setHeaderRowIndex(int headerRowIndex) { this.headerRowIndex = headerRowIndex; }
    public int getStartLineIndex() { return startLineIndex; }
    public void setStartLineIndex(int startLineIndex) { this.startLineIndex = startLineIndex; }
    public String getDelimiter() { return delimiter; }
    public void setDelimiter(String delimiter) { this.delimiter = delimiter; }
    public boolean isStats() { return stats; }
    public void setStats(boolean stats) { this.stats = stats; }
}