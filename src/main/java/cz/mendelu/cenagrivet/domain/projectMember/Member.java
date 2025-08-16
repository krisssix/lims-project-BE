package cz.mendelu.cenagrivet.domain.projectMember;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Member {

    @NotEmpty
    private String username;

    @NotEmpty
    private String color;

    @NotNull
    private Double salary;

    public Member(ProjectMember projectMember) {
        this.username = projectMember.getUser().getUsername();
        this.color = projectMember.getColor();
        this.salary = projectMember.getSalary();
    }
}
