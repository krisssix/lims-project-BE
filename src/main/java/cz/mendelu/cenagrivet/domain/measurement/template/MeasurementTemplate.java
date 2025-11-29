package cz.mendelu.cenagrivet.domain.measurement.template;

import cz. mendelu.cenagrivet.domain. project.Project;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java. util.List;

@Entity
@Data
@Table(name = "measurement_template")
public class MeasurementTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType. LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType. LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<MeasurementTemplateField> fields = new ArrayList<>();

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("blockIndex ASC")
    private List<MeasurementTemplateBlock> blocks = new ArrayList<>();
}