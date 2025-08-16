package cz.mendelu.cenagrivet.domain.projectMember;

import jakarta.persistence.Embeddable;
import lombok.Data;

import java.io.Serializable;

@Embeddable
@Data
public class ProjectMemberId implements Serializable {
    private Long projectId;
    private String username;
}
