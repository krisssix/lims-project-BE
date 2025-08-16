package cz.mendelu.cenagrivet.domain.board.boardCard.models;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoardCardPreview {
    private Long id;

    @NotEmpty
    private String name;

    @NotNull
    private Integer cardOrder;

    @NotNull
    private Long boardListId;

    private String memberUsername;

}
