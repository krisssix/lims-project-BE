package cz.mendelu.cenagrivet.domain.projectMember;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectMemberService {
    private final ProjectMemberRepository projectMemberRepository;

    public ProjectMemberService(ProjectMemberRepository projectMemberRepository) {
        this.projectMemberRepository = projectMemberRepository;
    }

    public ProjectMember create(ProjectMember projectMember) {
        return projectMemberRepository.save(projectMember);
    }

    public List<ProjectMember> findAllByUsername(String username) {
        return projectMemberRepository.findAllByUser_Username(username);
    }

    public List<ProjectMember> findAllByProjectId(Long projectId) {
        return projectMemberRepository.findAllByProject_Id(projectId);
    }
}
