package cz.mendelu.cenagrivet.domain.projectMember;

import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface ProjectMemberRepository extends CrudRepository<ProjectMember, ProjectMemberId> {
    List<ProjectMember> findAllByUser_Username(String username);
    List<ProjectMember> findAllByProject_Id(Long projectId);
}
