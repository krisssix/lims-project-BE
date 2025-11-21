package cz.mendelu.cenagrivet.domain.measurement.value;

import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MeasurementValueRepository extends CrudRepository<MeasurementValue, Long> {
    List<MeasurementValue> findByMeasurement(Measurement m);
    List<MeasurementValue> findByMeasurement_Id(Long measurementId);
}