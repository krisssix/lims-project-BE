package cz.mendelu.cenagrivet.domain.measurement.value;

import cz.mendelu.cenagrivet.domain.file.FileObject;
import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "measurement_value")
public class MeasurementValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @NotNull
    @Column(name = "record_index", nullable = false)
    private Integer recordIndex = 1;

    @NotNull
    @Column(name = "block_index", nullable = false)
    private Integer blockIndex = 1;

    @NotNull
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @NotNull
    @Column(name = "type", nullable = false, length = 32)
    private String type;

    @Column(name = "number_value")
    private Double numberValue;

    @Column(name = "text_value", length = 4000)
    private String textValue;

    @Column(name = "bool_value")
    private Boolean boolValue;

    @Column(name = "date_value")
    private Long dateValue;

    @Column(name = "file_url", length = 1024)
    @Deprecated
    private String fileUrl; // Deprecated - use file relation instead

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id")
    private FileObject file;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "measurement_id", nullable = false)
    private Measurement measurement;
}