package cz.mendelu.cenagrivet.domain.users;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.keycloak.representations.idm.UserRepresentation;

import java.util.List;

@Data
@NoArgsConstructor
public class UserResponse {
    private String username;
    private String email;

    public UserResponse(UserRepresentation userRepresentation){
        this.username = userRepresentation.getUsername();
        this.email = userRepresentation.getEmail();
    }

    public UserResponse(User user) {
        this.username = user.getUsername();
        this.email = user.getEmail();
    }

    List<UserResponse> toUsers(List<UserRepresentation> usersRepresentations) {
        return usersRepresentations.stream().map(UserResponse::new).toList();
    }



}
