package cz.mendelu.cenagrivet.domain.inventory;

import jakarta.validation.constraints.NotNull;

public record MeasurementInventoryLinkRequest(
        @NotNull Long inventoryItemId,
        Double quantityUsed,
        String note) {
}
