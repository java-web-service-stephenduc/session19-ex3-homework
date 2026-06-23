package com.re.ex.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class TokenServiceTest {

    private final TokenService tokenService = new TokenService();

    @Test
    void testAccessTokenExpirationIs15Minutes() {
        String username = "testUser";

        String token = tokenService.generateAccessToken(username);

        Claims claims = Jwts.parser()
                .verifyWith(tokenService.getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        long issuedMs = claims.getIssuedAt().getTime();
        long expirationMs = claims.getExpiration().getTime();
        long actualDurationMs = expirationMs - issuedMs;
        long expectedDurationMs = TimeUnit.MINUTES.toMillis(15);

        assertEquals(expectedDurationMs, actualDurationMs,
                "Token duration (expiration - issuedAt) should be exactly 15 minutes");
    }
}
