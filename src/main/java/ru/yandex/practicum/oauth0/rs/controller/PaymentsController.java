package ru.yandex.practicum.oauth0.rs.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.oauth0.rs.filter.JwtAuthenticationFilter;
import ru.yandex.practicum.oauth0.rs.security.ResourcePrincipal;
import ru.yandex.practicum.oauth0.rs.security.ScopeValidator;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentsController {

    private static final String REQUIRED_READ_SCOPE = "payments:read";
    private static final String REQUIRED_WRITE_SCOPE = "payments:write";

    private final ScopeValidator scopeValidator;

    @GetMapping
    public Map<String, Object> retrievePaymentList(
            @RequestAttribute(JwtAuthenticationFilter.PRINCIPAL_ATTRIBUTE_NAME) ResourcePrincipal authenticatedPrincipal) {

        scopeValidator.validateScopePresence(authenticatedPrincipal, REQUIRED_READ_SCOPE);

        log.info("Payment list requested by subject: {}", authenticatedPrincipal.getSubject());

        return Map.of(
                "requestedBy", authenticatedPrincipal.getSubject(),
                "payments", List.of(
                        Map.of("paymentId", 1, "amount", 4200.0, "currency", "USD"),
                        Map.of("paymentId", 2, "amount", 1500.0, "currency", "EUR")
                )
        );
    }

    @PostMapping
    public Map<String, Object> createNewPayment(
            @RequestAttribute(JwtAuthenticationFilter.PRINCIPAL_ATTRIBUTE_NAME) ResourcePrincipal authenticatedPrincipal,
            @RequestBody(required = false) Map<String, Object> paymentData) {

        scopeValidator.validateScopePresence(authenticatedPrincipal, REQUIRED_WRITE_SCOPE);

        log.info("Payment creation requested by subject: {}, data: {}",
                authenticatedPrincipal.getSubject(), paymentData);

        return Map.of(
                "operationStatus", "success",
                "createdBy", authenticatedPrincipal.getSubject(),
                "paymentDetails", paymentData != null ? paymentData : Map.of()
        );
    }
}
