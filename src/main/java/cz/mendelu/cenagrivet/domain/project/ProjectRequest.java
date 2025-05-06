package cz.mendelu.cenagrivet.domain.project;

import cz.mendelu.cenagrivet.utils.enums.BoardTemplate;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProjectRequest {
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

    @NotNull
    private BoardTemplate boardTemplate;

    public void toProject(Project project) {
        project.setName(name);
        project.setDescription(description);
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        project.setColor(color);
    }
}
