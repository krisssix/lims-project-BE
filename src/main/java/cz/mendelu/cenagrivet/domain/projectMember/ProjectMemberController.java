package cz.mendelu.cenagrivet.domain.projectMember;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.users.User;
import cz.mendelu.cenagrivet.domain.users.UserService;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/projectMember")
@Validated
@CrossOrigin(origins = "http://localhost:3000")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;
    private final UserService userService;
    private final ProjectService projectService;

    public ProjectMemberController(ProjectMemberService projectMemberService, UserService userService, ProjectService projectService) {
        this.projectMemberService = projectMemberService;
        this.userService = userService;
        this.projectService = projectService;
    }

    @PostMapping(value = "",produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<ProjectMemberResponse> createProjectMember(@RequestBody ProjectMemberRequest projectMemberRequest) {
        Project project = new Project();
        projectMemberRequest.getProjectRequest().toProject(project);
        Project savedProject = projectService.createProject(project).orElseThrow(() -> new RuntimeException("Could not create project"));

        List<Member> members = new ArrayList<>();

        projectMemberRequest.getMembers().forEach(member -> {
            User user = userService.syncUserFromKeycloakIfExists(member.getUsername());
            ProjectMember projectMember = projectMemberService.create(new ProjectMember(savedProject, user, member.getColor(), member.getSalary()));
            members.add(new Member(projectMember));
        });

        return new ObjectResponse<>(new ProjectMemberResponse(savedProject.getId(), members), 1);
    }

    @GetMapping(value = "/{projectId}",produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<ProjectMemberResponse> getAllProjectMembers(@PathVariable Long projectId){
        return new ObjectResponse<>(new ProjectMemberResponse(
                projectId,
                projectMemberService
                        .findAllByProjectId(projectId)
                        .stream()
                        .map(Member::new)
                        .toList()
        ), 1);
    }


}
