package cz.mendelu.cenagrivet.domain.board.boardCardTimer;

import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimer;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface CardTimerRepository extends CrudRepository<CardTimer, Long> {
    List<CardTimer> getAllByCard_Id(Long id);
    List<CardTimer> getCardTimerByCard_Project_IdAndEndTimeGreaterThan(Long id,Long from);
}
