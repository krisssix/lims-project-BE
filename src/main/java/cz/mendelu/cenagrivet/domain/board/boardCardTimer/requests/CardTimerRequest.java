package cz.mendelu.cenagrivet.domain.board.boardCardTimer.requests;

import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardService;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimer;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardTimerRequest {

    @NotEmpty
    private String username;

    @NotNull
    private Long startTime;

    @NotNull
    private Long endTime;

    @NotNull
    private Long cardId;

    public CardTimer toCardTimer(BoardCardService boardCardService) {
        CardTimer cardTimer = new CardTimer();
        cardTimer.setUsername(username);
        cardTimer.setStartTime(startTime);
        cardTimer.setEndTime(endTime);
        cardTimer.setCard(boardCardService.getBoardCard(cardId));
        return cardTimer;
    }
}
