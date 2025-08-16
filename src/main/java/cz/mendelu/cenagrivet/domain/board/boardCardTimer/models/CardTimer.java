package cz.mendelu.cenagrivet.domain.board.boardCardTimer.models;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "board_card_timer")
public class CardTimer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotEmpty
    private String username;

    @NotNull
    private Long startTime;

    @NotNull
    private Long endTime;

    @ManyToOne(fetch = FetchType.LAZY)
    private BoardCard card;
}
