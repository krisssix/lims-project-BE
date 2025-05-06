package cz.mendelu.cenagrivet.domain.board.boardCard.requests;

import cz.mendelu.cenagrivet.domain.board.boardList.responses.BoardListResponse;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Optional;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardsOrderRequest {
    @NotNull
    List<CardOrderRequest> cardOrderRequests;
}
