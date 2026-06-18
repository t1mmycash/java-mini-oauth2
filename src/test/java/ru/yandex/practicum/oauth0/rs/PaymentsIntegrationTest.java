package ru.yandex.practicum.oauth0.rs;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import ru.yandex.practicum.oauth0.AbstractResourceIntegrationTest;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SuppressWarnings({"rawtypes", "unchecked"})
class PaymentsIntegrationTest extends AbstractResourceIntegrationTest {

    private static final Instant CURRENT_TIME = Instant.now();
    private static final Instant FUTURE_TIME = CURRENT_TIME.plusSeconds(900);

    private ResponseEntity<Map> fetchPayments(HttpHeaders headers) {
        return rest.exchange(url("/api/payments"), HttpMethod.GET, new HttpEntity<>(headers), Map.class);
    }

    private ResponseEntity<Map> createPayment(String token) {
        HttpHeaders headers = bearer(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return rest.exchange(url("/api/payments"), HttpMethod.POST,
                new HttpEntity<>(Map.of("amount", 100, "currency", "USD"), headers), Map.class);
    }

    @Test
    void getPayments_withReadScope_returns200() {
        String token = mintAccessToken("u-1", null, List.of("payments:read"), CURRENT_TIME, FUTURE_TIME);

        ResponseEntity<Map> response = fetchPayments(bearer(token));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKey("payments");
        assertThat(response.getBody().get("requestedBy")).isEqualTo("u-1");
    }

    @Test
    void postPayment_withWriteScope_returns200() {
        String token = mintAccessToken("u-1", null, List.of("payments:read", "payments:write"), CURRENT_TIME, FUTURE_TIME);

        assertThat(createPayment(token).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void postPayment_withOnlyReadScope_returns403() {
        String token = mintAccessToken("u-1", null, List.of("payments:read"), CURRENT_TIME, FUTURE_TIME);

        assertThat(createPayment(token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void getPayments_withoutRequiredScope_returns403() {
        String token = mintAccessToken("u-1", null, List.of(), CURRENT_TIME, FUTURE_TIME);

        assertThat(fetchPayments(bearer(token)).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void getPayments_withoutToken_returns401() {
        assertThat(fetchPayments(new HttpHeaders()).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getPayments_withExpiredToken_returns401() {
        Instant past = CURRENT_TIME.minusSeconds(3600);
        String token = mintAccessToken("u-1", null, List.of("payments:read"), past.minusSeconds(60), past);

        assertThat(fetchPayments(bearer(token)).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getPayments_withTamperedSignature_returns401() {
        String token = mintAccessToken("u-1", null, List.of("payments:read"), CURRENT_TIME, FUTURE_TIME);
        String tamperedToken = modifySignature(token);

        assertThat(fetchPayments(bearer(tamperedToken)).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getPayments_withWrongAlgorithm_returns401() {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString("{\"alg\":\"none\",\"typ\":\"at+jwt\"}".getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString("{\"sub\":\"u-1\"}".getBytes(StandardCharsets.UTF_8));
        String token = header + "." + payload + ".AAAA";

        assertThat(fetchPayments(bearer(token)).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getPayments_withRevokedToken_returns401() {
        String token = mintAccessToken("u-1", null, List.of("payments:read"), CURRENT_TIME, FUTURE_TIME);
        String tokenId = jwtCodec.validateAndDecode(token).getTokenIdentifier();
        revocationStore.addToRevocationList(tokenId, FUTURE_TIME);

        assertThat(fetchPayments(bearer(token)).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getPayments_withRefreshTokenAudience_returns401() {
        String refreshToken = mintRefreshToken("u-1", null, UUID.randomUUID().toString(), CURRENT_TIME, FUTURE_TIME);

        assertThat(fetchPayments(bearer(refreshToken)).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private String modifySignature(String token) {
        String[] parts = token.split("\\.");
        char firstChar = parts[2].charAt(0);
        char replacementChar = (firstChar == 'A') ? 'B' : 'A';
        return parts[0] + "." + parts[1] + "." + replacementChar + parts[2].substring(1);
    }
}
