package cz.mendelu.cenagrivet.domain.reservation.device;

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

    // Krátký kód používaný v UI (M1, M2, Spektro1…)
    @NotEmpty
    @Column(nullable = false)
    private String code;

    @NotEmpty
    @Column(nullable = false)
    private String name;

    // Volitelně barva pro UI (deep-purple, teal…)
    private String color;
}