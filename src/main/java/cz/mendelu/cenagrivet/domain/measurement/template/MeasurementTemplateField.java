package cz.mendelu.cenagrivet.domain.measurement.template;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@Table(name = "measurement_template_field")
public class MeasurementTemplateField {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @NotEmpty
    @Column(nullable = false)
    private String type; // 'float' | 'int' | 'text' | 'file' | 'bool' | 'date'

    @NotNull
    @Column(nullable = false)
    private Boolean required = Boolean.FALSE;

    @NotEmpty
    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id", nullable = false)
    private MeasurementTemplate template;
}