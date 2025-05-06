package cz.mendelu.cenagrivet.domain.board.boardCard.requests;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardDescriptionRequest {
    private String description;
}
