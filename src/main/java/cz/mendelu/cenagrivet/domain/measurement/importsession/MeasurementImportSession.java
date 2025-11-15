package cz.mendelu.cenagrivet.domain.measurement.importsession;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(name="measurement_import_session")
public class MeasurementImportSession {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="project_id", nullable=false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=32)
    private SessionState state;

    @Column(name="created_at", nullable=false)
    private Long createdAt;

    @Column(name="updated_at", nullable=false)
    private Long updatedAt;

    @Column(name="source_type", length=32)
    private String sourceType;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="template_id")
    private MeasurementTemplate template;

    // JSON payloads → TEXT
    @Lob @Column(name="raw_headers_json", columnDefinition = "text")
    private String rawHeadersJson;

    @Lob @Column(name="normalized_headers_json", columnDefinition = "text")
    private String normalizedHeadersJson;

    @Lob @Column(name="mapping_json", columnDefinition = "text")
    private String mappingJson;

    @Lob @Column(name="summary_rows_json", columnDefinition = "text")
    private String summaryRowsJson;

    @Lob @Column(name="error_json", columnDefinition = "text")
    private String errorJson;

    @OneToMany(mappedBy="session", cascade=CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rowIndex ASC")
    private List<MeasurementImportSessionLine> lines = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        long now = Instant.now().toEpochMilli();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now().toEpochMilli();
    }
}