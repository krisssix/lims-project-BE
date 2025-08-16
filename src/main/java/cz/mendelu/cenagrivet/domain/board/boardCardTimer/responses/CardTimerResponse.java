package cz.mendelu.cenagrivet.domain.board.boardCardTimer.responses;

import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimer;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardTimerResponse {
    @NotNull
    private Long id;

    @NotEmpty
    private String username;

    @NotNull
    private Long startTime;

    @NotNull
    private Long endTime;

    @NotNull
    private Long duration;

    @NotNull
    private Long cardId;

    public CardTimerResponse(CardTimer cardTimer) {
        this.id = cardTimer.getId();
        this.username = cardTimer.getUsername();
        this.startTime = cardTimer.getStartTime();
        this.endTime = cardTimer.getEndTime();
        this.cardId = cardTimer.getCard().getId();
        this.duration = cardTimer.getEndTime() - cardTimer.getStartTime();
    }
}
