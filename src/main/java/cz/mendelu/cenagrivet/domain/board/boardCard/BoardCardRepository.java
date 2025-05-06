package cz.mendelu.cenagrivet.domain.board.boardCard;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import org.springframework.data.repository.CrudRepository;

public interface BoardCardRepository extends CrudRepository<BoardCard, Long> {
}
