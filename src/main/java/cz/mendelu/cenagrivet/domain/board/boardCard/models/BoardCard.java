package cz.mendelu.cenagrivet.domain.board.boardCard.models;

import cz.mendelu.cenagrivet.domain.board.boardCardComment.CardComment;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimer;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import cz.mendelu.cenagrivet.domain.project.Project;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BoardCard {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotEmpty
    private String name;

    @NotNull
    private Integer cardOrder;

    private String description;

    private String memberUsername;

    @ManyToOne(fetch = FetchType.LAZY)
    private BoardList boardList;

    @ManyToOne(fetch = FetchType.LAZY)
    private Project project;

    @OneToMany(mappedBy = "card",cascade = CascadeType.ALL)
    private List<CardComment> cardComments = new ArrayList<>();

    @OneToMany(mappedBy = "card", cascade = CascadeType.ALL)
    private List<CardTimer> cardTimers = new ArrayList<>();
}
