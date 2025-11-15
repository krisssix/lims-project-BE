package cz.mendelu.cenagrivet.domain.measurement.importsession;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name="measurement_import_session_line")
public class MeasurementImportSessionLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="session_id", nullable=false)
    private MeasurementImportSession session;

    @Column(name="row_index", nullable=false)
    private Integer rowIndex;

    // JSON řádek → TEXT
    @Lob @Column(name="raw_row_json", columnDefinition = "text")
    private String rawRowJson;

    @Column(name="classified_type", length=32)
    private String classifiedType; // NORMAL / SUMMARY / EMPTY / ERROR

    @Lob @Column(name="validation_errors_json", columnDefinition = "text")
    private String validationErrorsJson;
}