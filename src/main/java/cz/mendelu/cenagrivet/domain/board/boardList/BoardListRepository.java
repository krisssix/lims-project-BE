package cz.mendelu.cenagrivet.domain.board.boardList;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BoardListRepository extends CrudRepository<BoardList, Long> {
    List<BoardList> findByProject_IdOrderByListOrderAsc(Long projectId);
    BoardList getById(Long id);
}
