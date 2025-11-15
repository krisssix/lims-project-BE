package cz.mendelu.cenagrivet.domain.measurement.importsession;

import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MeasurementImportSessionRepository extends CrudRepository<MeasurementImportSession, Long> {
    List<MeasurementImportSession> findByProject_IdOrderByCreatedAtDesc(Long projectId);
}