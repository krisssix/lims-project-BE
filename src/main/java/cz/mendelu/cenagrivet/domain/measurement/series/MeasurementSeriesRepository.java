package cz.mendelu.cenagrivet.domain.measurement.series;

import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MeasurementSeriesRepository extends CrudRepository<MeasurementSeries, Long> {
    List<MeasurementSeries> findByMeasurement_Id(Long measurementId);
    void deleteByMeasurement_Id(Long measurementId);
}
