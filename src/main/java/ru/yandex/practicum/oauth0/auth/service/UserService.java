package ru.yandex.practicum.oauth0.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.oauth0.auth.exception.OAuthException;
import ru.yandex.practicum.oauth0.auth.model.Permission;
import ru.yandex.practicum.oauth0.auth.model.User;
import ru.yandex.practicum.oauth0.auth.repository.UserRepository;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public User authenticate(String username, String password) {
        log.debug("User authentication attempt: '{}'", username);

        User foundUser = userRepository.fetchUserWithRolesAndPermissionsByUsername(username)
                .orElseThrow(OAuthException::userAuthenticationFailed);

        boolean passwordMatch = BCrypt.checkpw(password, foundUser.getPasswordHash());
        if (!passwordMatch) {
            log.warn("Authentication failed for user: '{}' - invalid password", username);
            throw OAuthException.userAuthenticationFailed();
        }

        log.debug("User '{}' authenticated successfully", username);
        return foundUser;
    }

    @Transactional(readOnly = true)
    public User getUserById(Long userId) {
        log.debug("Retrieving user by ID: {}", userId);

        return userRepository.fetchUserWithRolesAndPermissionsById(userId)
                .orElseThrow(OAuthException::userAuthenticationFailed);
    }

    public Set<String> extractScopesFromUser(User user) {
        Set<String> collectedScopes = new TreeSet<>();

        user.getRoles().forEach(role -> {
            role.getPermissions().forEach(permission -> {
                collectedScopes.add(permission.getName());
            });
        });

        log.debug("Extracted scopes {} for user '{}'", collectedScopes, user.getUsername());
        return collectedScopes;
    }

    @Transactional(readOnly = true)
    public boolean userExists(String username) {
        return userRepository.existsByUsername(username);
    }

    @Transactional(readOnly = true)
    public Set<String> getUserRoleNames(User user) {
        Set<String> roleNames = new HashSet<>();
        user.getRoles().forEach(role -> roleNames.add(role.getName()));
        return roleNames;
    }
}
