package cz.mendelu.cenagrivet.domain.board.boardCardTimer.responses;

import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimerGroupedByUsername;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CardTimerGroupByUsernameResponse {
    @NotEmpty
    private String username;

    @NotNull
    private Long sumTime;

    public CardTimerGroupByUsernameResponse(CardTimerGroupedByUsername cardTimerGroupedByUsername) {
        this.username = cardTimerGroupedByUsername.getUsername();
        this.sumTime = cardTimerGroupedByUsername.getSumTime();
    }
}
