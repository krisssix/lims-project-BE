package cz.mendelu.cenagrivet.domain.board.boardCardComment;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CardCommentResponse {
    @NotNull
    private Long id;

    @NotEmpty
    private String username;

    @NotEmpty
    private String message;

    @NotNull
    private Long cardId;

    public CardCommentResponse(CardComment cardComment) {
        this.id = cardComment.getId();
        this.username = cardComment.getUsername();
        this.message = cardComment.getMessage();
        this.cardId = cardComment.getCard().getId();
    }
}
