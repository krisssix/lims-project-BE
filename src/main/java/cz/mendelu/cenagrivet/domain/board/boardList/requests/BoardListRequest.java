package cz.mendelu.cenagrivet.domain.board.boardList.requests;

import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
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
public class BoardListRequest {
    @NotEmpty
    private String name;

    @NotNull
    private Integer listOrder;

    @NotNull
    private Long projectId;

    public void toBoardList(BoardList boardList, ProjectService projectService){
        boardList.setName(name);
        boardList.setListOrder(listOrder);
        boardList.setProject(projectService.getProjectById(projectId).orElseThrow(() -> new NotFoundException("Project not found")));
    }
}
