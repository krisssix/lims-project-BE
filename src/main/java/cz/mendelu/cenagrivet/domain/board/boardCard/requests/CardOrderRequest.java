package cz.mendelu.cenagrivet.domain.board.boardCard.requests;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardOrderRequest {
    @NotNull
    Long cardId;

    @NotNull
    Long boardListId;

    @NotNull
    Integer newOrder;
}
