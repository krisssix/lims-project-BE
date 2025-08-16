package cz.mendelu.cenagrivet.domain.board.boardCard.models;

import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import cz.mendelu.cenagrivet.domain.project.Project;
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
}
