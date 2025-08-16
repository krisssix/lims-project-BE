package cz.mendelu.cenagrivet.domain.users;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.projectMember.ProjectMember;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.keycloak.representations.idm.UserRepresentation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "users")
public class User {

    @Id
    @NotEmpty
    private String username;

    @NotNull
    private String email;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<ProjectMember> projectMembers = new ArrayList<>();

    public User(UserRepresentation userRepresentation) {
        this.username = userRepresentation.getUsername();
        this.email = userRepresentation.getEmail();
        this.projectMembers = new ArrayList<>();
    }
}
