package cz.mendelu.cenagrivet.domain.board.boardCard.responses;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCardPreview;
import cz.mendelu.cenagrivet.domain.board.boardList.responses.BoardListResponse;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class CardsOrderResponse {

    @NotNull
    List<BoardCardPreview> cardsPreview;

    @NotNull
    BoardListResponse updatedBoardList;

}
