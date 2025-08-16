package cz.mendelu.cenagrivet.domain.project;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends CrudRepository<Project, Long> {

    @Query("SELECT p FROM Project p JOIN p.projectMembers pm WHERE pm.user.username = :username")
    List<Project> findAllByProjectMemberUsername(@Param("username") String username);

}
