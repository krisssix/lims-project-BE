package cz.mendelu.cenagrivet.domain.measurement.value;

import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Jednotlivá hodnota měření (sloupec) v konkrétním záznamu (recordu) dané session.
 * Více recordů (opakování) je realizováno přes pole recordIndex.
 *
 * Backward compatibility:
 *  - Starší data bez recordIndex dostanou hodnotu 1 (DB default).
 *  - recordIndex = 1 znamená první (a často jediný) záznam.
 *
 * Indexy (viz Liquibase):
 *  - (measurement_id, record_index, order_index) pro rychlý výběr pořadí hodnot v konkrétním recordu.
 */

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "measurement_value")
public class MeasurementValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @NotNull
    @Column(name = "record_index", nullable = false)
    private Integer recordIndex = 1; // NEW

    @NotNull
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @NotNull
    @Column(name = "type", nullable = false, length = 32)
    private String type; // 'float'|'int'|'text'|'file'|'bool'|'date'

    @Column(name = "number_value")
    private Double numberValue;

    @Column(name = "text_value", length = 4000)
    private String textValue;

    @Column(name = "bool_value")
    private Boolean boolValue;

    @Column(name = "date_value")
    private Long dateValue; // epoch ms (pro jednoduchost)

    @Column(name = "file_url", length = 1024)
    private String fileUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "measurement_id", nullable = false)
    private Measurement measurement;
}