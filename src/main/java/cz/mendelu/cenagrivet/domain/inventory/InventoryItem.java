package cz.mendelu.cenagrivet.domain.inventory;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.utils.jpa.InstantToLongMillisConverter;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Data
@NoArgsConstructor
@Table(name = "inventory_item")
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotEmpty
    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 64)
    private String code;

    @Column(length = 2000)
    private String description;

    @Column
    private Double quantity = 0.0;

    @Column(length = 32)
    private String unit;

    @Column(length = 255)
    private String location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private InventoryCategory category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Convert(converter = InstantToLongMillisConverter.class)
    @Column(name = "created_at")
    private Instant createdAt;

    @Convert(converter = InstantToLongMillisConverter.class)
    @Column(name = "updated_at")
    private Instant updatedAt;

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
}
