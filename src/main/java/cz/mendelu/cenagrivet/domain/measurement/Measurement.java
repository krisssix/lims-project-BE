package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeries;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasurementValue;
import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.utils.jpa.InstantToLongMillisConverter;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Measurement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double value;
    private String type;
    private String unit;

    @NotNull
    @Convert(converter = InstantToLongMillisConverter.class)
    private Instant timestamp; // DATUM MĚŘENÍ - z importu nebo manuálně

    @Convert(converter = InstantToLongMillisConverter.class)
    @Column(name = "created_at")
    private Instant createdAt; // DATUM VLOŽENÍ - automaticky při insertu

    @Convert(converter = InstantToLongMillisConverter.class)
    @Column(name = "updated_at")
    private Instant updatedAt; // DATUM ZMĚNY - automaticky při update

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "board_card_id")
    private BoardCard boardCard;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private MeasurementTemplate template;

    @Column(name = "group_id", length = 128)
    private String groupId;

    @Column(name = "note", columnDefinition = "LONGTEXT")
    private String note; // Markdown notebook content

    @Column(name = "measured_by_username", length = 255)
    private String measuredByUsername;

    @Column(name = "status", length = 20)
    private String status = "PUBLISHED"; // DRAFT or PUBLISHED

    @Column(name = "zenodo_record_id")
    private Long zenodoRecordId; // Zenodo record ID for versioning

    @Column(name = "zenodo_doi", length = 100)
    private String zenodoDoi; // DOI from Zenodo after publishing

    @Column(name = "data_hash", length = 64)
    private String dataHash; // SHA-256 hash for data integrity verification

    @OneToMany(mappedBy = "measurement", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("blockIndex ASC, recordIndex ASC, orderIndex ASC")
    private List<MeasurementValue> values = new ArrayList<>();

    @OneToMany(mappedBy = "measurement", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MeasurementSeries> series = new ArrayList<>();
}