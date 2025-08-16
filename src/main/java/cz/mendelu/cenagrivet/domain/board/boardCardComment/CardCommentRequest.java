package cz.mendelu.cenagrivet.domain.board.boardCardComment;

import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardService;
import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardCommentRequest {

    @NotEmpty
    private String username;

    @NotEmpty
    private String message;

    @NotNull
    private Long cardId;

    public CardComment toCardComment(BoardCardService boardCardService) {
        CardComment cardComment = new CardComment();
        cardComment.setUsername(username);
        cardComment.setMessage(message);
        cardComment.setCard(boardCardService.getBoardCard(cardId));
        return cardComment;
    }

}
