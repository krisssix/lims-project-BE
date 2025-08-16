package cz.mendelu.cenagrivet.domain.board.boardCardComment;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "board_card_comment")
public class CardComment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotEmpty
    private String username;

    @NotEmpty
    private String message;

    @ManyToOne(fetch = FetchType.LAZY)
    private BoardCard card;
}
