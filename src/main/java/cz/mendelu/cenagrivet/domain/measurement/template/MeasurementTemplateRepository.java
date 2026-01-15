package cz.mendelu.cenagrivet.domain.measurement.template;

import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MeasurementTemplateRepository extends CrudRepository<MeasurementTemplate, Long> {
        List<MeasurementTemplate> findByProject_IdOrderByNameAsc(Long projectId);

        List<MeasurementTemplate> findByNameAndDevice_IdAndProject_IdAndStatus(
                        String name, Long deviceId, Long projectId, TemplateStatus status);

        List<MeasurementTemplate> findByNameAndDevice_IdAndProject_Id(
                        String name, Long deviceId, Long projectId);

        boolean existsByNameAndDevice_IdAndProject_Id(String name, Long deviceId, Long projectId);

        boolean existsByNameAndDevice_IdAndProject_IdAndIdNot(String name, Long deviceId, Long projectId, Long id);
}