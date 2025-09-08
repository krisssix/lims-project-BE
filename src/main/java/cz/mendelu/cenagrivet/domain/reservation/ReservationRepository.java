package cz.mendelu.cenagrivet.domain.reservation;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReservationRepository extends CrudRepository<Reservation, Long> {

    @Query("""
           select r
           from Reservation r
           where r.project.id = :projectId
             and r.endTime > :fromTs
             and r.startTime < :toTs
           """)
    List<Reservation> findOverlappingInProject(@Param("projectId") Long projectId,
                                               @Param("fromTs") Long fromTs,
                                               @Param("toTs") Long toTs);

    @Query("""
           select r
           from Reservation r
           where r.project.id = :projectId
             and r.device.code in :deviceCodes
             and r.endTime > :fromTs
             and r.startTime < :toTs
           """)
    List<Reservation> findOverlappingInProjectFiltered(@Param("projectId") Long projectId,
                                                       @Param("fromTs") Long fromTs,
                                                       @Param("toTs") Long toTs,
                                                       @Param("deviceCodes") Collection<String> deviceCodes);
}