package cz.mendelu.cenagrivet.domain.projectMember;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectRequest;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProjectMemberRequest {

    @NotNull
    private ProjectRequest projectRequest;

    @NotNull
    private List<Member> members;
}
