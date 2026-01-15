package cz.mendelu.cenagrivet.domain.measurement.importing;

import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import jakarta.persistence.*;
import lombok.Data;

/**
 * Entita pro uložení mapování sloupců/bloků při importu.
 * 
 * <p>
 * Ukládá si, že sloupec s daným názvem v CSV/Excel souboru
 * byl uživatelem mapován na konkrétní pole šablony nebo typ série.
 * Při příštím importu se toto mapování použije automaticky.
 * </p>
 * 
 * <h3>Typy mapování:</h3>
 * <ul>
 * <li><b>VALUE</b> - mapování sloupce na pole šablony (MeasurementValue)</li>
 * <li><b>SERIES</b> - mapování bloku na datovou sérii (MeasurementSeries)</li>
 * </ul>
 * 
 * <h3>Příklad VALUE mapování:</h3>
 * 
 * <pre>
 * Sloupec "Teplota [°C]" -> pole "temperature" v šabloně
 * mappingType=VALUE, targetFieldName="temperature"
 * </pre>
 * 
 * <h3>Příklad SERIES mapování:</h3>
 * 
 * <pre>
 * Blok "Size Distribution" -> seriesType=SIZE_DISTRIBUTION
 * mappingType=SERIES, targetSeriesType="SIZE_DISTRIBUTION"
 * </pre>
 */
@Entity
@Data
@Table(name = "column_mapping_profile", indexes = {
        @Index(name = "idx_cmp_template_source", columnList = "template_id, source_column_normalized"),
        @Index(name = "idx_cmp_template_type", columnList = "template_id, mapping_type")
})
public class ColumnMappingProfile {

    public static final String TYPE_VALUE = "VALUE";
    public static final String TYPE_SERIES = "SERIES";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Šablona, ke které mapování patří.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id", nullable = false)
    private MeasurementTemplate template;

    /**
     * Typ mapování: VALUE (sloupec -> pole) nebo SERIES (blok -> série).
     */
    @Column(name = "mapping_type", nullable = false, length = 20)
    private String mappingType = TYPE_VALUE;

    /**
     * Normalizovaný název sloupce/bloku ze zdrojového souboru.
     * Např. "teplota_c" (z původního "Teplota [°C]")
     * Nebo "size_distribution" pro blok série.
     */
    @Column(name = "source_column_normalized", nullable = false, length = 255)
    private String sourceColumnNormalized;

    /**
     * Původní (raw) název sloupce/bloku pro zobrazení uživateli.
     */
    @Column(name = "source_column_raw", length = 255)
    private String sourceColumnRaw;

    /**
     * Název cílového pole v šabloně (pro VALUE mapování).
     */
    @Column(name = "target_field_name", length = 255)
    private String targetFieldName;

    /**
     * Typ cílové série (pro SERIES mapování).
     * Např. SIZE_DISTRIBUTION, X_INTENSITY, VOLUME_DISTRIBUTION.
     */
    @Column(name = "target_series_type", length = 50)
    private String targetSeriesType;

    /**
     * Kolikrát bylo toto mapování použito.
     * Slouží pro řazení a confidence.
     */
    @Column(name = "use_count", nullable = false)
    private Integer useCount = 1;

    /**
     * Kdy bylo mapování naposledy použito (epoch millis).
     */
    @Column(name = "last_used_at")
    private Long lastUsedAt;

    /**
     * Kdy bylo mapování vytvořeno (epoch millis).
     */
    @Column(name = "created_at")
    private Long createdAt;

    @PrePersist
    protected void onCreate() {
        long now = System.currentTimeMillis();
        if (createdAt == null) {
            createdAt = now;
        }
        lastUsedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        lastUsedAt = System.currentTimeMillis();
    }

    /**
     * Pomocná metoda pro vytvoření VALUE mapování.
     */
    public static ColumnMappingProfile createValueMapping(
            MeasurementTemplate template,
            String sourceNormalized,
            String sourceRaw,
            String targetFieldName) {
        ColumnMappingProfile p = new ColumnMappingProfile();
        p.setTemplate(template);
        p.setMappingType(TYPE_VALUE);
        p.setSourceColumnNormalized(sourceNormalized);
        p.setSourceColumnRaw(sourceRaw);
        p.setTargetFieldName(targetFieldName);
        return p;
    }

    /**
     * Pomocná metoda pro vytvoření SERIES mapování.
     */
    public static ColumnMappingProfile createSeriesMapping(
            MeasurementTemplate template,
            String sourceNormalized,
            String sourceRaw,
            String targetSeriesType) {
        ColumnMappingProfile p = new ColumnMappingProfile();
        p.setTemplate(template);
        p.setMappingType(TYPE_SERIES);
        p.setSourceColumnNormalized(sourceNormalized);
        p.setSourceColumnRaw(sourceRaw);
        p.setTargetSeriesType(targetSeriesType);
        return p;
    }
}
