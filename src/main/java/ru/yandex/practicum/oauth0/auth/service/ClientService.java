package ru.yandex.practicum.oauth0.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.oauth0.auth.config.ClientScopeProperties;
import ru.yandex.practicum.oauth0.auth.exception.OAuthException;
import ru.yandex.practicum.oauth0.auth.model.Client;
import ru.yandex.practicum.oauth0.auth.repository.ClientRepository;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final ClientScopeProperties clientScopeProperties;

    @Transactional(readOnly = true)
    public Client authenticate(String clientId, String clientSecret) {
        log.debug("Attempting to authenticate client with id: '{}'", clientId);

        Client client = clientRepository.findById(clientId)
                .orElseThrow(OAuthException::clientAuthenticationFailed);

        boolean credentialsValid = BCrypt.checkpw(clientSecret, client.getClientSecretHash());
        if (!credentialsValid) {
            log.warn("Authentication failed for client: '{}' - invalid secret", clientId);
            throw OAuthException.clientAuthenticationFailed();
        }

        log.debug("Client '{}' authenticated successfully", clientId);
        return client;
    }

    public Set<String> resolveScopesForClient(String clientId) {
        String scopesConfig = clientScopeProperties.getClientScopes().get(clientId);

        if (scopesConfig == null || scopesConfig.trim().isEmpty()) {
            log.warn("No scope configuration found for client: '{}'", clientId);
            return Collections.emptySet();
        }

        Set<String> result = new TreeSet<>();
        StringTokenizer tokenizer = new StringTokenizer(scopesConfig.trim(), " ");
        while (tokenizer.hasMoreTokens()) {
            result.add(tokenizer.nextToken());
        }

        log.debug("Resolved scopes for client '{}': {}", clientId, result);
        return result;
    }

    @Transactional(readOnly = true)
    public boolean isClientActive(String clientId) {
        return clientRepository.existsById(clientId);
    }

    @Transactional(readOnly = true)
    public Client getClientInfo(String clientId) {
        return clientRepository.findById(clientId)
                .orElseThrow(() -> OAuthException.clientAuthenticationFailed());
    }
}