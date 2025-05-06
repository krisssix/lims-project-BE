package cz.mendelu.cenagrivet.domain.board.boardCard.responses;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class BoardCardResponse {
    @NotNull
    Long id;

    @NotEmpty
    String name;

    String description;

    @NotNull
    Integer cardOrder;

    @NotNull
    Long boardListId;

    @NotNull
    Long projectId;

    public BoardCardResponse(BoardCard boardCard) {
        this.id = boardCard.getId();
        this.name = boardCard.getName();
        this.cardOrder = boardCard.getCardOrder();
        this.boardListId = boardCard.getBoardList().getId();
        this.projectId = boardCard.getProject().getId();
        this.description = boardCard.getDescription();
    }
}
