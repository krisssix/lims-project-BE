package cz.mendelu.cenagrivet.domain.measurement.template;

import jakarta.persistence.*;
import lombok. Data;

@Entity
@Data
@Table(name = "measurement_template_field")
public class MeasurementTemplateField {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(nullable = false, length = 32)
    private String type;

    @Column(nullable = false)
    private Boolean required;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType. LAZY, optional = false)
    @JoinColumn(name = "template_id", nullable = false)
    private MeasurementTemplate template;

    @ManyToOne(fetch = FetchType. LAZY)
    @JoinColumn(name = "block_id")
    private MeasurementTemplateBlock block;
}