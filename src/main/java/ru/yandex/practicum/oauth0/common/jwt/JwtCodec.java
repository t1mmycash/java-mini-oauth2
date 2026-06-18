package ru.yandex.practicum.oauth0.common.jwt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.oauth0.common.config.AuthProperties;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtCodec {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String JWT_ALGORITHM = "HS256";

    private static final ObjectMapper JSON_OBJECT_MAPPER = new ObjectMapper();
    private static final Base64.Encoder URL_BASE64_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_BASE64_DECODER = Base64.getUrlDecoder();
    private static final TypeReference<LinkedHashMap<String, Object>> CLAIM_MAP_TYPE = new TypeReference<>() {};

    private final AuthProperties securityProperties;

    public String createSignedToken(String tokenType, Map<String, Object> claims) {
        Map<String, Object> headerMap = new LinkedHashMap<>();
        headerMap.put("alg", JWT_ALGORITHM);
        headerMap.put("typ", tokenType);

        String headerEncoded = serializeToBase64Url(headerMap);
        String payloadEncoded = serializeToBase64Url(claims);
        String dataToSign = headerEncoded + "." + payloadEncoded;
        String signature = URL_BASE64_ENCODER.encodeToString(computeHmacSignature(dataToSign));

        return dataToSign + "." + signature;
    }

    public DecodedJwt validateAndDecode(String rawToken) {
        if (rawToken == null) {
            throw new JwtException(JwtException.FailureReason.MALFORMED, "Token cannot be null");
        }

        String[] tokenParts = rawToken.split("\\.");
        if (tokenParts.length != 3) {
            throw new JwtException(JwtException.FailureReason.MALFORMED, "Token must have exactly three segments");
        }

        JsonNode headerNode = decodeFromBase64Url(tokenParts[0]);
        String algorithm = headerNode.path("alg").asText(null);
        if (!JWT_ALGORITHM.equals(algorithm)) {
            throw new JwtException(JwtException.FailureReason.ALG_MISMATCH, "Unsupported algorithm: " + algorithm);
        }

        String signingInput = tokenParts[0] + "." + tokenParts[1];
        byte[] expectedSignature = computeHmacSignature(signingInput);

        byte[] actualSignature;
        try {
            actualSignature = URL_BASE64_DECODER.decode(tokenParts[2]);
        } catch (IllegalArgumentException exception) {
            throw new JwtException(JwtException.FailureReason.MALFORMED, "Invalid base64url signature");
        }

        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            throw new JwtException(JwtException.FailureReason.INVALID_SIGNATURE, "Signature verification failed");
        }

        Map<String, Object> claimMap = JSON_OBJECT_MAPPER.convertValue(
                decodeFromBase64Url(tokenParts[1]),
                CLAIM_MAP_TYPE
        );

        String tokenType = headerNode.path("typ").asText(null);

        return new DecodedJwt(algorithm, tokenType, claimMap);
    }

    public void verifyTokenTimeWindow(DecodedJwt decodedToken) {
        Duration allowedSkew = securityProperties.getClockSkew();
        Instant currentTime = Instant.now();

        Instant expirationTime = decodedToken.getExpirationTime();
        if (expirationTime == null) {
            throw new JwtException(JwtException.FailureReason.EXPIRED, "Token missing expiration claim");
        }

        Instant expirationWithSkew = expirationTime.plus(allowedSkew);
        if (currentTime.isAfter(expirationWithSkew)) {
            throw new JwtException(JwtException.FailureReason.EXPIRED, "Token has expired");
        }

        Instant issuedAtTime = decodedToken.getIssuedAtTime();
        if (issuedAtTime != null) {
            Instant issuedWithSkew = issuedAtTime.minus(allowedSkew);
            if (currentTime.isBefore(issuedWithSkew)) {
                throw new JwtException(JwtException.FailureReason.EXPIRED, "Token is not yet valid");
            }
        }
    }

    private String serializeToBase64Url(Map<String, Object> dataMap) {
        try {
            byte[] jsonBytes = JSON_OBJECT_MAPPER.writeValueAsBytes(dataMap);
            return URL_BASE64_ENCODER.encodeToString(jsonBytes);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize data to JSON", exception);
        }
    }

    private JsonNode decodeFromBase64Url(String encodedSegment) {
        try {
            byte[] decodedBytes = URL_BASE64_DECODER.decode(encodedSegment);
            return JSON_OBJECT_MAPPER.readTree(decodedBytes);
        } catch (IllegalArgumentException | IOException exception) {
            throw new JwtException(JwtException.FailureReason.MALFORMED, "Invalid base64url JSON segment");
        }
    }

    private byte[] computeHmacSignature(String dataToSign) {
        try {
            Mac hmacInstance = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec secretKey = new SecretKeySpec(
                    securityProperties.getHmacSigningKey(),
                    HMAC_ALGORITHM
            );
            hmacInstance.init(secretKey);
            return hmacInstance.doFinal(dataToSign.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Failed to compute HMAC signature", exception);
        }
    }
}