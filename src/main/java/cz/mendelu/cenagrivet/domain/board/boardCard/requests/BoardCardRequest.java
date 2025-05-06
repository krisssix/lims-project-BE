package cz.mendelu.cenagrivet.domain.board.boardCard.requests;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardListService;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoardCardRequest {
    @NotEmpty
    String name;

    @NotNull
    Long boardListId;

    String description;

    @NotNull
    private Integer cardOrder;

    @NotNull
    Long projectId;

    public void toBoardCard(BoardCard boardCard, BoardListService boardListService, ProjectService projectService) {
        boardCard.setName(name);
        boardCard.setCardOrder(cardOrder);
        boardCard.setDescription(description);
        boardCard.setBoardList(boardListService.getBoardListById(boardListId).orElseThrow(NotFoundException::new));
        boardCard.setProject(projectService.getProjectById(projectId).orElseThrow(NotFoundException::new));
    }
}
