package cz.mendelu.cenagrivet.domain.project;

import cz.mendelu.cenagrivet.domain.board.boardList.BoardListService;
import cz.mendelu.cenagrivet.domain.projectMember.ProjectMember;
import cz.mendelu.cenagrivet.domain.projectMember.ProjectMemberService;
import cz.mendelu.cenagrivet.utils.enums.BoardTemplate;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProjectService {
    private final ProjectRepository projectRepository;
    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public List<Project> getAllProjects() {
        List<Project> projects = new ArrayList<>();
        projectRepository.findAll().forEach(projects::add);
        return projects;
    }

    public List<Project> getAllProjectsContainsUsername(String username, ProjectMemberService projectMemberService) {
        return projectMemberService.findAllByUsername(username)
                .stream()
                .map(ProjectMember::getProject)
                .toList();
    }

    public Optional<Project> createProject (Project project){
        return Optional.of(projectRepository.save(project));
    }

    public Optional<Project> getProjectById(Long id){
        return projectRepository.findById(id);
    }

}
