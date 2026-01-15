package cz.mendelu.cenagrivet.domain.inventory;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectRepository;
import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import cz.mendelu.cenagrivet.domain.measurement.MeasurementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryItemRepository itemRepository;
    private final InventoryCategoryRepository categoryRepository;
    private final MeasurementInventoryLinkRepository linkRepository;
    private final ProjectRepository projectRepository;
    private final MeasurementRepository measurementRepository;

    // --- Categories ---

    public List<InventoryCategoryResponse> getCategoriesByProject(Long projectId) {
        return categoryRepository.findByProjectId(projectId)
                .stream()
                .map(InventoryCategoryResponse::from)
                .toList();
    }

    @Transactional
    public InventoryCategoryResponse createCategory(Long projectId, String name, String description, String color) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        InventoryCategory category = new InventoryCategory();
        category.setName(name);
        category.setDescription(description);
        category.setColor(color);
        category.setProject(project);

        return InventoryCategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long categoryId) {
        categoryRepository.deleteById(categoryId);
    }

    // --- Items ---

    public List<InventoryItemResponse> getItemsByProject(Long projectId) {
        return itemRepository.findByProjectId(projectId)
                .stream()
                .map(InventoryItemResponse::from)
                .toList();
    }

    public List<InventoryItemResponse> getItemsByCategory(Long categoryId) {
        return itemRepository.findByCategoryId(categoryId)
                .stream()
                .map(InventoryItemResponse::from)
                .toList();
    }

    @Transactional
    public InventoryItemResponse createItem(Long projectId, InventoryItemRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        InventoryItem item = new InventoryItem();
        item.setName(request.name());
        item.setCode(request.code());
        item.setDescription(request.description());
        item.setQuantity(request.quantity() != null ? request.quantity() : 0.0);
        item.setUnit(request.unit());
        item.setLocation(request.location());
        item.setProject(project);

        if (request.categoryId() != null) {
            InventoryCategory category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found"));
            item.setCategory(category);
        }

        return InventoryItemResponse.from(itemRepository.save(item));
    }

    @Transactional
    public InventoryItemResponse updateItem(Long itemId, InventoryItemRequest request) {
        InventoryItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        item.setName(request.name());
        item.setCode(request.code());
        item.setDescription(request.description());
        item.setQuantity(request.quantity() != null ? request.quantity() : 0.0);
        item.setUnit(request.unit());
        item.setLocation(request.location());

        if (request.categoryId() != null) {
            InventoryCategory category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found"));
            item.setCategory(category);
        } else {
            item.setCategory(null);
        }

        return InventoryItemResponse.from(itemRepository.save(item));
    }

    @Transactional
    public void deleteItem(Long itemId) {
        itemRepository.deleteById(itemId);
    }

    // --- Measurement Links ---

    public List<MeasurementInventoryLinkResponse> getLinksByMeasurement(Long measurementId) {
        return linkRepository.findByMeasurementId(measurementId)
                .stream()
                .map(MeasurementInventoryLinkResponse::from)
                .toList();
    }

    @Transactional
    public MeasurementInventoryLinkResponse createLink(Long measurementId, MeasurementInventoryLinkRequest request) {
        Measurement measurement = measurementRepository.findById(measurementId)
                .orElseThrow(() -> new IllegalArgumentException("Measurement not found"));

        InventoryItem item = itemRepository.findById(request.inventoryItemId())
                .orElseThrow(() -> new IllegalArgumentException("Inventory item not found"));

        MeasurementInventoryLink link = new MeasurementInventoryLink();
        link.setMeasurement(measurement);
        link.setInventoryItem(item);
        link.setQuantityUsed(request.quantityUsed());
        link.setNote(request.note());

        return MeasurementInventoryLinkResponse.from(linkRepository.save(link));
    }

    @Transactional
    public void deleteLink(Long linkId) {
        linkRepository.deleteById(linkId);
    }
}
