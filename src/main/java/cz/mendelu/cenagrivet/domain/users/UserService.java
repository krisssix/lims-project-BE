package cz.mendelu.cenagrivet.domain.users;

import cz.mendelu.cenagrivet.config.keycloack.KeycloakProperties;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;


@Service
public class UserService {

    private final Keycloak keycloak;
    private final KeycloakProperties keycloakProperties;
    private final UserRepository userRepository;

    public UserService(KeycloakProperties keycloakProperties, UserRepository userRepository, Keycloak keycloak) {
        this.keycloakProperties = keycloakProperties;
        this.userRepository = userRepository;
        this.keycloak = keycloak;
    }


    public List<UserResponse> getUsers(){
       List<UserRepresentation> keycloakUsers = keycloak.realm(keycloakProperties.getRealm()).users().list();
       return new UserResponse().toUsers(keycloakUsers);
    }

    public List<UserResponse> getAllUsersExcept(String username){
        return getUsers()
                .stream()
                .filter(user -> !Objects.equals(user.getUsername(), username))
                .toList();
    }

    public Optional<UserRepresentation> findByUsernameOnKeycloak(String username){
        List<UserRepresentation> userRepresentation = keycloak.realm(keycloakProperties.getRealm()).users().searchByUsername(username, true);
        return userRepresentation.isEmpty() ? Optional.empty() : Optional.of(userRepresentation.get(0));
    }

    public User createUser(UserRepresentation userRepresentation){
        User user = new User(userRepresentation);
        return userRepository.save(user);
    }

    public Optional<User> findByUsername(String username){
        return userRepository.findByUsername(username);
    }


    public User syncUserFromKeycloakIfExists(String username){
        UserRepresentation userRepresentation = findByUsernameOnKeycloak(username)
                .orElseThrow(() -> new NotFoundException("User with " + username + " username not found on keycloak"));
        Optional<User> user = findByUsername(username);
        return user.orElseGet(() -> createUser(userRepresentation));
    }


}
