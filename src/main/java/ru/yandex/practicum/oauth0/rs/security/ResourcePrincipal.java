package ru.yandex.practicum.oauth0.rs.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

@Getter
@RequiredArgsConstructor
public class ResourcePrincipal {

    private final String subject;
    private final Set<String> grantedScopes;

    public boolean isScopeGranted(String scopeToCheck) {
        return grantedScopes.contains(scopeToCheck);
    }
}
