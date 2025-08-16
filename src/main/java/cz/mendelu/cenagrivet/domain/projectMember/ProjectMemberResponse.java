package cz.mendelu.cenagrivet.domain.projectMember;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectMemberResponse {
    @NotNull
    private Long projectId;

    @NotNull
    private List<Member> members = new ArrayList<>();
}
