package cz.mendelu.cenagrivet.domain.measurement.template;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Normalizovaná entita bloku v šabloně.
 */
@Entity
@Data
@NoArgsConstructor
@Table(name = "measurement_template_block")
public class MeasurementTemplateBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "block_index", nullable = false)
    private Integer blockIndex;

    @NotEmpty
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id", nullable = false)
    private MeasurementTemplate template;

    @OneToMany(mappedBy = "block", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<MeasurementTemplateField> fields = new ArrayList<>();
}