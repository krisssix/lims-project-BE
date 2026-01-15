package cz.mendelu.cenagrivet.domain.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    List<InventoryItem> findByProjectId(Long projectId);

    List<InventoryItem> findByCategoryId(Long categoryId);

    List<InventoryItem> findByProjectIdAndCategoryId(Long projectId, Long categoryId);
}
