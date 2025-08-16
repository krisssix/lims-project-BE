package cz.mendelu.cenagrivet.domain.projectMember;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.users.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectMember {
    @EmbeddedId
    private ProjectMemberId id = new ProjectMemberId();

    @ManyToOne
    @MapsId("projectId")
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne
    @MapsId("username")
    @JoinColumn(name = "username")
    private User user;

    @NotEmpty
    private String color;

    @NotNull
    private Double salary;

    public ProjectMember(Project project, User user, String color, Double salary) {
        this.project = project;
        this.user = user;
        this.color = color;
        this.salary = salary;
        this.id.setProjectId(project.getId());
        this.id.setUsername(user.getUsername());
    }
}
