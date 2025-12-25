package cz.mendelu.cenagrivet.domain.measurement.series;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class MeasurementSeriesResponse {
    private Long id;
    private String seriesType;
    private String seriesName;
    private String seriesScope;
    private Integer linkedRecordIndex;
    private String linkedRecordDescription;
    private List<Double> xValues;
    private List<Double> yValues;
    private String xUnit;
    private String yUnit;

    private static final ObjectMapper mapper = new ObjectMapper();

    public MeasurementSeriesResponse(MeasurementSeries s) {
        this.id = s.getId();
        this.seriesType = s.getSeriesType();
        this.seriesName = s.getSeriesName();
        this.seriesScope = s.getSeriesScope();
        this.linkedRecordIndex = s.getLinkedRecordIndex();
        this.linkedRecordDescription = s.getLinkedRecordDescription();
        this.xUnit = s.getXUnit();
        this.yUnit = s.getYUnit();

        // DEBUG - přidej před try block
        System.out.println("=== SERIES DEBUG ===");
        System.out.println("seriesType: " + s.getSeriesType());
        System.out.println("xValuesJson: " + s.getXValuesJson());
        System.out.println("yValuesJson: " + s.getYValuesJson());
        System.out.println("====================");

        // Parse JSON strings to lists
        try {
            this.xValues = mapper.readValue(s.getXValuesJson(),
                    new TypeReference<List<Double>>() {
                    });
            this.yValues = mapper.readValue(s.getYValuesJson(),
                    new TypeReference<List<Double>>() {
                    });
        } catch (Exception e) {
            System.out.println("PARSE ERROR: " + e.getMessage()); // Přidej i toto
            this.xValues = List.of();
            this.yValues = List.of();
        }
    }
}