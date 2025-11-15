package cz.mendelu.cenagrivet.domain.measurement.value;

import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name = "measurement_value")
public class MeasurementValue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String type; // FLOAT, TEXT, BOOLEAN, DATE, JSON, FILE

    @Column(name = "number_value")
    private Double numberValue;

    @Column(name = "text_value", length = 4000)
    private String textValue;

    @Column(name = "bool_value")
    private Boolean boolValue;

    @Column(name = "date_value")
    private Long dateValue; // epoch millis

    @Column(name = "file_url", length = 1024)
    private String fileUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "measurement_id", nullable = false)
    private Measurement measurement;
}