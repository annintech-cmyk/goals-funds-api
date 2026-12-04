package com.annintech.goalsfunds.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Plain JUnit 5 test, no Spring and no mocks: the real encoder signs a token and the
 * real decoder (the one the security filter uses) checks it.
 */
class JwtRoundTripTest {

    private static final String SECRET = "unit-test-secret-that-is-at-least-32-bytes";

    private final SecurityConfig config = new SecurityConfig();
    private TokenService tokenService;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        SecretKey key = config.jwtSecretKey(SECRET);
        tokenService = new TokenService(config.jwtEncoder(key), 60);
        decoder = config.jwtDecoder(key);
    }

    @Test
    void tokenIssuedAtLoginIsAcceptedByTheDecoder() {
        String token = tokenService.issueToken("ann@example.com", "Ann");

        Jwt jwt = decoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo("ann@example.com");
        assertThat(jwt.getClaimAsString("name")).isEqualTo("Ann");
        assertThat(jwt.getExpiresAt()).isAfter(jwt.getIssuedAt());
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = tokenService.issueToken("ann@example.com", "Ann");
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

        assertThatThrownBy(() -> decoder.decode(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        SecretKey otherKey = config.jwtSecretKey("a-completely-different-secret-32-bytes-long");
        String foreignToken = new TokenService(config.jwtEncoder(otherKey), 60).issueToken("eve@example.com", "Eve");

        assertThatThrownBy(() -> decoder.decode(foreignToken)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        // Sign a token that expired 5 minutes ago (beyond the decoder's 60-second clock skew)
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("ann@example.com")
                .issuedAt(now.minus(Duration.ofMinutes(65)))
                .expiresAt(now.minus(Duration.ofMinutes(5)))
                .build();
        String expired = config.jwtEncoder(config.jwtSecretKey(SECRET))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        assertThatThrownBy(() -> decoder.decode(expired)).isInstanceOf(JwtException.class);
    }

    @Test
    void secretShorterThan32BytesIsRefusedAtStartup() {
        assertThatThrownBy(() -> config.jwtSecretKey("too-short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }
}
