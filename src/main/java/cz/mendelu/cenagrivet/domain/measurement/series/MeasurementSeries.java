package cz.mendelu.cenagrivet.domain.measurement.series;

import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "measurement_series")
public class MeasurementSeries {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "measurement_id", nullable = false)
    private Measurement measurement;

    @Column(name = "linked_record_index")
    private Integer linkedRecordIndex;

    @Column(name = "linked_record_description", length = 255)
    private String linkedRecordDescription;

    @Column(name = "series_type", length = 50, nullable = false)
    private String seriesType; // X_INTENSITY, SIZE_DISTRIBUTION, VOLUME_DISTRIBUTION

    @Column(name = "series_scope", length = 20)
    private String seriesScope; // "record" (default) or "summary" (measurement-level average)

    @Column(name = "series_name", length = 100)
    private String seriesName;

    @Column(name = "x_values", columnDefinition = "text")
    private String xValuesJson; // JSON array jako string

    @Column(name = "y_values", columnDefinition = "text")
    private String yValuesJson; // JSON array jako string

    @Column(name = "x_unit", length = 20)
    private String xUnit;

    @Column(name = "y_unit", length = 20)
    private String yUnit;
}
