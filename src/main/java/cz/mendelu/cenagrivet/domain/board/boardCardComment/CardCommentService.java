package cz.mendelu.cenagrivet.domain.board.boardCardComment;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CardCommentService {
    private final CardCommentRepository cardCommentRepository;
    public CardCommentService(CardCommentRepository cardCommentRepository) {
        this.cardCommentRepository = cardCommentRepository;
    }

    public CardComment saveCardComment(CardComment cardComment) {
        return cardCommentRepository.save(cardComment);
    }

    public List<CardComment> getCardCommentByCardId(Long id) {
        return cardCommentRepository.getAllByCard_Id(id);
    }
}
