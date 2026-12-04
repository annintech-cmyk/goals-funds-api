package com.annintech.goalsfunds.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test with Mockito: the JwtEncoder is a mock, so we only check WHAT TokenService
 * asks it to sign (the claims), not the cryptography.
 */
@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    private JwtEncoder encoder;

    @Test
    void issueTokenPutsEmailNameAndExpiryInTheClaims() {
        Jwt fakeJwt = Jwt.withTokenValue("signed-token").header("alg", "HS256").subject("x").build();
        when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(fakeJwt);
        TokenService tokenService = new TokenService(encoder, 60);

        String token = tokenService.issueToken("ann@example.com", "Ann");

        assertThat(token).isEqualTo("signed-token");

        // Capture the argument the service passed to the mock and inspect it
        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(encoder).encode(captor.capture());
        JwtClaimsSet claims = captor.getValue().getClaims();

        assertThat(claims.getSubject()).isEqualTo("ann@example.com");
        assertThat(claims.<String>getClaim("name")).isEqualTo("Ann");
        assertThat(claims.getClaims().get("iss")).isEqualTo("goals-funds-api");
        assertThat(claims.getExpiresAt())
                .isCloseTo(Instant.now().plus(Duration.ofMinutes(60)), within(5, ChronoUnit.SECONDS));
        assertThat(captor.getValue().getJwsHeader().getAlgorithm().getName()).isEqualTo("HS256");
    }

    @Test
    void expirySecondsComesFromMinutes() {
        assertThat(new TokenService(encoder, 15).getExpirySeconds()).isEqualTo(900);
    }
}
