package cz.mendelu.cenagrivet.domain.measurement.template;

import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MeasurementTemplateRepository extends CrudRepository<MeasurementTemplate, Long> {
    List<MeasurementTemplate> findByProject_IdOrderByNameAsc(Long projectId);
}