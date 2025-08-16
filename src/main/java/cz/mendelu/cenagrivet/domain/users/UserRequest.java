package cz.mendelu.cenagrivet.domain.users;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserRequest {
    @NotNull
    private String username;

    public User toUser(){
        User user = new User();
        user.setUsername(username);
        return user;
    }
}
