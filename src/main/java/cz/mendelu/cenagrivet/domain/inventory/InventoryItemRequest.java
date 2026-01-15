package cz.mendelu.cenagrivet.domain.inventory;

import jakarta.validation.constraints.NotEmpty;

public record InventoryItemRequest(
        @NotEmpty String name,
        String code,
        String description,
        Double quantity,
        String unit,
        String location,
        Long categoryId) {
}
