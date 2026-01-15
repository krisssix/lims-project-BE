package cz.mendelu.cenagrivet.domain.inventory;

import java.time.Instant;

public record InventoryItemResponse(
        Long id,
        String name,
        String code,
        String description,
        Double quantity,
        String unit,
        String location,
        Long categoryId,
        String categoryName,
        Long projectId,
        Instant createdAt,
        Instant updatedAt) {
    public static InventoryItemResponse from(InventoryItem item) {
        return new InventoryItemResponse(
                item.getId(),
                item.getName(),
                item.getCode(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnit(),
                item.getLocation(),
                item.getCategory() != null ? item.getCategory().getId() : null,
                item.getCategory() != null ? item.getCategory().getName() : null,
                item.getProject().getId(),
                item.getCreatedAt(),
                item.getUpdatedAt());
    }
}
