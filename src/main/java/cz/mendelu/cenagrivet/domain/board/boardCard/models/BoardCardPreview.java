package cz.mendelu.cenagrivet.domain.board.boardCard.models;

import cz.mendelu.cenagrivet.domain.board.boardCardTimer.CardTimerService;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimerGroupedByUsername;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoardCardPreview {
    private Long id;

    @NotEmpty
    private String name;

    @NotNull
    private Integer cardOrder;

    @NotNull
    private Long boardListId;

    private String memberUsername;

    private List<CardTimerGroupedByUsername> cardTimerGroupedByUsernameList = new ArrayList<>();

    public BoardCardPreview(BoardCard boardCard, CardTimerService cardTimerService) {
        this.id = boardCard.getId();
        this.name = boardCard.getName();
        this.cardOrder = boardCard.getCardOrder();
        this.boardListId = boardCard.getBoardList().getId();
        this.memberUsername = boardCard.getMemberUsername();
        this.cardTimerGroupedByUsernameList = cardTimerService.getGroupedByUsername(boardCard);
    }

}
