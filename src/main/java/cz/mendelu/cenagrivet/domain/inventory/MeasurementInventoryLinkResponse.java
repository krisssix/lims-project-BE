package cz.mendelu.cenagrivet.domain.inventory;

public record MeasurementInventoryLinkResponse(
        Long id,
        Long measurementId,
        Long inventoryItemId,
        String inventoryItemName,
        Double quantityUsed,
        String note) {
    public static MeasurementInventoryLinkResponse from(MeasurementInventoryLink link) {
        return new MeasurementInventoryLinkResponse(
                link.getId(),
                link.getMeasurement().getId(),
                link.getInventoryItem().getId(),
                link.getInventoryItem().getName(),
                link.getQuantityUsed(),
                link.getNote());
    }
}
