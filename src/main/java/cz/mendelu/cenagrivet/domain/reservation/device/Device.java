package cz.mendelu.cenagrivet.domain.reservation.device;

import cz.mendelu.cenagrivet.domain.project.Project;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@Table(name = "device", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotEmpty
    @Column(nullable = false, length = 64, unique = true, updatable = false)
    private String code; // krátký kód, immutable (používá se v Measurement.unit)

    @NotEmpty
    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 64)
    private String color;

    @Column(nullable = false)
    private Boolean active = Boolean.TRUE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;
}