package cz.mendelu.cenagrivet.domain.board.boardList.responses;

import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ListNameResponse {

    @NotEmpty
    String name;

    @NotNull
    Long boardListId;

    public ListNameResponse(BoardList boardList) {
        this.name = boardList.getName();
        this.boardListId = boardList.getId();
    }
}
