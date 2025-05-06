package cz.mendelu.cenagrivet.domain.project;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import cz.mendelu.cenagrivet.utils.enums.BoardTemplate;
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
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotEmpty
    private String name;

    @NotEmpty
    private String description;

    @NotNull
    private Long startDate;

    @NotNull
    private Long endDate;

    @NotEmpty
    private String color;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<BoardList> boardLists = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<BoardCard> boardCards = new ArrayList<>();
}
