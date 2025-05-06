package cz.mendelu.cenagrivet.domain.board.boardList.responses;


import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ListOrderResponse {
    Long boardListId;
    Integer newOrder;

    public ListOrderResponse(BoardList boardList){
        this.boardListId = boardList.getId();
        this.newOrder = boardList.getListOrder();
    }
}
