package cz.mendelu.cenagrivet.domain.project;

import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import jakarta.validation.ValidationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("project")
@Validated
public class ProjectController {
    private final ProjectService projectService;

    @Autowired
    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping(value = "", produces = "application/json")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Valid
    public ArrayResponse<ProjectResponse> getAllProjects() {
        return ArrayResponse.of(
                projectService.getAllProjects(),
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
        return ObjectResponse.of(response, ProjectResponse::new);
    }
}
