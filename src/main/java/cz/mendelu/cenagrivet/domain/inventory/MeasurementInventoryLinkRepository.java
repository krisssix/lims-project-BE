package cz.mendelu.cenagrivet.domain.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MeasurementInventoryLinkRepository extends JpaRepository<MeasurementInventoryLink, Long> {
    List<MeasurementInventoryLink> findByMeasurementId(Long measurementId);

    List<MeasurementInventoryLink> findByInventoryItemId(Long inventoryItemId);

    void deleteByMeasurementId(Long measurementId);
}
