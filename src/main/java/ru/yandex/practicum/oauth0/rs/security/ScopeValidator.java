package ru.yandex.practicum.oauth0.rs.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.oauth0.rs.exception.InsufficientScopeException;

@Slf4j
@Component
public class ScopeValidator {

    public void validateScopePresence(ResourcePrincipal principal, String requiredScope) {
        if (principal == null) {
            log.warn("Access denied: no principal provided");
            throw new InsufficientScopeException(requiredScope);
        }

        if (!principal.isScopeGranted(requiredScope)) {
            log.warn("Access denied for subject '{}': missing required scope '{}'",
                    principal.getSubject(), requiredScope);
            throw new InsufficientScopeException(requiredScope);
        }

        log.debug("Scope validation passed for subject '{}' with scope '{}'",
                principal.getSubject(), requiredScope);
    }
}
