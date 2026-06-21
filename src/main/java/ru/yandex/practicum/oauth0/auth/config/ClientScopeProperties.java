package ru.yandex.practicum.oauth0.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "oauth")
public class ClientScopeProperties {

    private Map<String, String> clientScopes = new HashMap<>();

    public String getScopesForClient(String clientId) {
        return clientScopes.getOrDefault(clientId, "");
    }

    public boolean hasScopesConfigured(String clientId) {
        String scopes = clientScopes.get(clientId);
        return scopes != null && !scopes.trim().isEmpty();
    }
}
