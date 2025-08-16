package cz.mendelu.cenagrivet.domain.board.boardCard.requests;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Optional;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CardMemberUsernameRequest {
    private String memberUsername;
}
