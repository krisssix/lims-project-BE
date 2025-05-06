package cz.mendelu.cenagrivet.domain.board.boardCard.responses;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;


@Data
@AllArgsConstructor
public class CardNameResponse {
    @NotNull
    Long id;

    @NotEmpty
    String name;

    public CardNameResponse(BoardCard boardCard) {
        this.id = boardCard.getId();
        this.name = boardCard.getName();
    }
}
