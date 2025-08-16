package cz.mendelu.cenagrivet.domain.board.boardList.responses;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCardPreview;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.CardTimerService;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
public class BoardListResponse {
    @NotNull
    private Long id;

    @NotEmpty
    private String name;

    @NotNull
    private Integer listOrder;

    @NotNull
    private Long projectId;

    private List<BoardCardPreview> cards;

    public BoardListResponse(BoardList boardList, CardTimerService  cardTimerService) {
        this.id = boardList.getId();
        this.name = boardList.getName();
        this.projectId = boardList.getProject().getId();
        this.listOrder = boardList.getListOrder();
        this.cards = boardList.getBoardCards().stream()
                .map(card -> new BoardCardPreview(
                        card.getId(),
                        card.getName(),
                        card.getCardOrder(),
                        card.getBoardList().getId(),
                        card.getMemberUsername(),
                        cardTimerService.getGroupedByUsername(card)
                ))
                .collect(Collectors.toList());
    }
}
