package cz.mendelu.cenagrivet.domain.measurement;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One measurement can have N typed values (float/int/text/bool/date/file).
 * For files we keep fileUrl (or future storage reference).
 * orderIndex keeps the template order.
 */
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "measurement_value")
public class MeasurementValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private Integer orderIndex;

    @NotEmpty
    private String name;

    @NotEmpty
    private String type; // 'float' | 'int' | 'text' | 'file' | 'bool' | 'date'

    private Double numberValue; // for float/int
    @Column(length = 4000)
    private String textValue;   // for text or serialized metadata
    private Boolean boolValue;  // for bool
    private Long dateValue;     // epoch millis (local) for date
    private String fileUrl;     // optional: path/url

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "measurement_id", nullable = false)
    private Measurement measurement;
}