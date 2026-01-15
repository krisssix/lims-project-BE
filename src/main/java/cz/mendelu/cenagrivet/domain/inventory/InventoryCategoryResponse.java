package cz.mendelu.cenagrivet.domain.inventory;

public record InventoryCategoryResponse(
        Long id,
        String name,
        String description,
        String color,
        Long projectId) {
    public static InventoryCategoryResponse from(InventoryCategory category) {
        return new InventoryCategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.getColor(),
                category.getProject().getId());
    }
}
