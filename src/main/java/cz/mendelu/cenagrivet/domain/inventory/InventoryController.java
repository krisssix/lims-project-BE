package cz.mendelu.cenagrivet.domain.inventory;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    // --- Categories ---

    @GetMapping("/categories")
    public List<InventoryCategoryResponse> getCategories(@PathVariable Long projectId) {
        return inventoryService.getCategoriesByProject(projectId);
    }

    @PostMapping("/categories")
    public InventoryCategoryResponse createCategory(
            @PathVariable Long projectId,
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String color) {
        return inventoryService.createCategory(projectId, name, description, color);
    }

    @DeleteMapping("/categories/{categoryId}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long projectId, @PathVariable Long categoryId) {
        inventoryService.deleteCategory(categoryId);
        return ResponseEntity.noContent().build();
    }

    // --- Items ---

    @GetMapping("/items")
    public List<InventoryItemResponse> getItems(
            @PathVariable Long projectId,
            @RequestParam(required = false) Long categoryId) {
        if (categoryId != null) {
            return inventoryService.getItemsByCategory(categoryId);
        }
        return inventoryService.getItemsByProject(projectId);
    }

    @PostMapping("/items")
    public InventoryItemResponse createItem(
            @PathVariable Long projectId,
            @Valid @RequestBody InventoryItemRequest request) {
        return inventoryService.createItem(projectId, request);
    }

    @PutMapping("/items/{itemId}")
    public InventoryItemResponse updateItem(
            @PathVariable Long projectId,
            @PathVariable Long itemId,
            @Valid @RequestBody InventoryItemRequest request) {
        return inventoryService.updateItem(itemId, request);
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> deleteItem(@PathVariable Long projectId, @PathVariable Long itemId) {
        inventoryService.deleteItem(itemId);
        return ResponseEntity.noContent().build();
    }

    // --- Measurement Links ---

    @GetMapping("/measurements/{measurementId}/links")
    public List<MeasurementInventoryLinkResponse> getMeasurementLinks(
            @PathVariable Long projectId,
            @PathVariable Long measurementId) {
        return inventoryService.getLinksByMeasurement(measurementId);
    }

    @PostMapping("/measurements/{measurementId}/links")
    public MeasurementInventoryLinkResponse createMeasurementLink(
            @PathVariable Long projectId,
            @PathVariable Long measurementId,
            @Valid @RequestBody MeasurementInventoryLinkRequest request) {
        return inventoryService.createLink(measurementId, request);
    }

    @DeleteMapping("/links/{linkId}")
    public ResponseEntity<Void> deleteLink(@PathVariable Long projectId, @PathVariable Long linkId) {
        inventoryService.deleteLink(linkId);
        return ResponseEntity.noContent().build();
    }
}
