package cz.mendelu.cenagrivet.domain.board.boardCard.responses;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CardMemberUsernameResponse {
    @NotNull
    Long id;

    private String memberUsername;

    public CardMemberUsernameResponse(BoardCard boardCard) {
        memberUsername =  boardCard.getMemberUsername();
    }
}
