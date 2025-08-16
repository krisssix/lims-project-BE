package cz.mendelu.cenagrivet.domain.board.boardCardTimer.models;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardTimerGroupedByUsername {
    @NotEmpty
    private String username;

    @NotNull
    private Long sumTime;
}
