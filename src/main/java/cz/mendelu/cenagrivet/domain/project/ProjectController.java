package cz.mendelu.cenagrivet.domain.project;

import cz.mendelu.cenagrivet.domain.board.boardList.BoardListService;
import cz.mendelu.cenagrivet.domain.projectMember.ProjectMemberService;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import jakarta.validation.ValidationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("project")
@Validated
public class ProjectController {
    private final ProjectService projectService;
    private final BoardListService boardListService;
    private final ProjectMemberService projectMemberService;

    @Autowired
    public ProjectController(ProjectService projectService, BoardListService boardListService, ProjectMemberService projectMemberService) {
        this.projectService = projectService;
        this.boardListService = boardListService;
        this.projectMemberService = projectMemberService;
    }

    @GetMapping(value = "", produces = "application/json")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ArrayResponse<ProjectResponse> getAllProjects(
            @RequestParam Boolean isMe,
            @RequestParam(required = false) String username,
            @AuthenticationPrincipal Jwt jwt
    ) {
        if(!isMe && username == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must be provided when isMe is false.");
        }
        if (isMe && jwt == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }

        return ArrayResponse.of(
                projectService.getAllProjectsContainsUsername(
                        isMe ? jwt.getClaim("preferred_username") : username,
                        projectMemberService
                ),
                ProjectResponse::new
        );
    }

    @PostMapping(value = "",produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Valid
    public ObjectResponse<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest projectRequest) {
        Project project = new Project();
        projectRequest.toProject(project);
        Project response = projectService.createProject(project).orElseThrow(ValidationException::new);
        boardListService.createBoard(projectRequest.getBoardTemplate(), response.getId(), projectService);
        return ObjectResponse.of(response, ProjectResponse::new);
    }

    @GetMapping(value = "/{id}", produces = "application/json")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Valid
    public ObjectResponse<ProjectResponse> getProjectById(@PathVariable("id") Long id) {
        Project project = projectService.getProjectById(id).orElseThrow(ValidationException::new);
        return ObjectResponse.of(project, ProjectResponse::new);
    }
}
