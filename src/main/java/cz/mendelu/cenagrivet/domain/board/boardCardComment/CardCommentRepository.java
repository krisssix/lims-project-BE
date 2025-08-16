package cz.mendelu.cenagrivet.domain.board.boardCardComment;

import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface CardCommentRepository extends CrudRepository<CardComment, Long> {
    List<CardComment> getAllByCard_Id(Long id);
}
