package cz.mendelu.cenagrivet.domain.measurement;

import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MeasurementRepository extends CrudRepository<Measurement, Long> {
    /**
     * Najde všechna měření patřící projektům (přes boardCard → boardList → project),
     * seřazená podle času (timestamp) vzestupně.
     */
    List<Measurement> findByBoardCard_Project_IdOrderByTimestampAsc(Long projectId);

    /**
     * Najde všechna měření pro konkrétní kartu (boardCardId),
     * seřazená podle času vzestupně.
     */
    List<Measurement> findByBoardCard_IdOrderByTimestampAsc(Long boardCardId);

    List<Measurement> findByProject_IdOrderByTimestampAsc(Long projectId);

}
