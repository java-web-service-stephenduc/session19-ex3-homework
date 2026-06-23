package com.re.ex.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

public class InsecureTokenService {

    private static final String JWT_SECRET_KEY_ENV = System.getenv("JWT_SECRET_KEY");

    private static final SecretKey SECRET_KEY;

    static {
        if (JWT_SECRET_KEY_ENV != null && JWT_SECRET_KEY_ENV.getBytes().length >= 32) {
            SECRET_KEY = Keys.hmacShaKeyFor(JWT_SECRET_KEY_ENV.getBytes());
        } else {
            throw new IllegalStateException(
                "JWT_SECRET_KEY environment variable must be set with at least 32 bytes (256 bits) for HS256");
        }
    }

    private static final long ACCESS_TOKEN_EXPIRATION_MINUTES = 15;

    private SecretKey getSigningKey() {
        return SECRET_KEY;
    }

    public String generateAccessToken(String username) {
        Instant now = Instant.now();
        Instant expiry = now.plus(ACCESS_TOKEN_EXPIRATION_MINUTES, ChronoUnit.MINUTES);
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(getSigningKey())
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            System.out.println("Token validation failed: " + e.getMessage());
            return false;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== InsecureTokenService - Fixed Version ===");
        System.out.println("Secret Key loaded from environment variable (JWT_SECRET_KEY)");
        System.out.println();

        InsecureTokenService service = new InsecureTokenService();
        String username = "testUser";

        // ---- 1. Valid token ----
        String validToken = service.generateAccessToken(username);
        System.out.println("1. Valid Token generated for user: " + username);
        System.out.println("   Token: " + validToken);
        System.out.println("   Validation result: " + service.validateToken(validToken));
        System.out.println();

        // ---- 2. Forged token with WRONG secret key must be rejected ----
        SecretKey attackerKey = Keys.hmacShaKeyFor(
            "ThisIsADifferentKeyThatIsNotTheRealOne12345678".getBytes());
        String forgedToken = Jwts.builder()
                .setSubject("admin")
                .setIssuedAt(new Date())
                .setExpiration(Date.from(Instant.now().plus(30, ChronoUnit.DAYS)))
                .signWith(attackerKey)
                .compact();
        System.out.println("2. Attacker forged token (wrong secret key):");
        System.out.println("   Token: " + forgedToken);
        System.out.println("   Validation result: " + service.validateToken(forgedToken));
        System.out.println();

        // ---- 3. Token expiration demonstration (3 seconds for demo) ----
        long shortExpirationMs = TimeUnit.SECONDS.toMillis(3);
        Instant now = Instant.now();
        String shortLivedToken = Jwts.builder()
                .setSubject("demoUser")
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusMillis(shortExpirationMs)))
                .signWith(service.getSigningKey())
                .compact();
        System.out.println("3. Short-lived token (expires in 3 seconds):");
        System.out.println("   Token: " + shortLivedToken);
        System.out.println("   Validation before sleep: " + service.validateToken(shortLivedToken));
        System.out.println("   Waiting 4 seconds...");
        Thread.sleep(4000);
        System.out.println("   Validation after 4 seconds: " + service.validateToken(shortLivedToken));
        System.out.println();

        // ---- 4. Show production expiration value ----
        System.out.println("4. Production Access Token expiration: "
                + ACCESS_TOKEN_EXPIRATION_MINUTES + " minutes ("
                + TimeUnit.MINUTES.toMillis(ACCESS_TOKEN_EXPIRATION_MINUTES) + " ms)");
    }
}
