package cz.mendelu.cenagrivet.domain.users;

import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
@Validated
@CrossOrigin(origins = "http://localhost:3000")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ArrayResponse<UserResponse> getUsers() {
        List<UserResponse> users = userService.getUsers();
        return new ArrayResponse<>(users, users.size());
    }

    @GetMapping(value = "/getAllExcept/{username}", produces = "application/json")
    public ArrayResponse<UserResponse> getAllUsersExceptCurrent(@PathVariable String username) {
        List<UserResponse> users = userService.getAllUsersExcept(username);
        return new ArrayResponse<>(users, users.size());
    }

    @PostMapping(value = "/")
    public ObjectResponse<UserResponse> createUser(@RequestBody UserRequest userRequest) {
        // check if user exists in keycloak
        UserRepresentation userRepresentation = userService.findByUsernameOnKeycloak(userRequest.getUsername())
                .orElseThrow(() -> new NotFoundException("User with " + userRequest.getUsername() + " username not found on keycloak"));
        // save
        User user = userService.createUser(userRepresentation);
        return new ObjectResponse<>(new UserResponse(user), 1);
    }

}
