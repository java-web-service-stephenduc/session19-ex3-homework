package com.re.ex.service;

import com.re.ex.model.RefreshToken;
import com.re.ex.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;

    public RefreshTokenService(RefreshTokenRepository repository) {
        this.repository = repository;
    }

    public RefreshToken createRefreshToken(String userId, String deviceId) {
        String token = UUID.randomUUID().toString();
        Instant expiry = Instant.now().plus(30, ChronoUnit.DAYS);
        RefreshToken refreshToken = new RefreshToken(token, userId, deviceId, expiry);
        return repository.save(refreshToken);
    }

    public Optional<RefreshToken> findByToken(String token) {
        return repository.findByToken(token);
    }

    public boolean validateToken(String token) {
        return repository.findByToken(token)
                .map(rt -> !rt.isRevoked() && rt.getExpiryDate().isAfter(Instant.now()))
                .orElse(false);
    }

    @Transactional
    public void revokeTokenByUserIdAndDeviceId(String userId, String deviceId) {
        repository.deleteByUserIdAndDeviceId(userId, deviceId);
    }

    @Transactional
    public void revokeAllTokensByUserId(String userId) {
        repository.deleteAllByUserId(userId);
    }

    public void cleanupExpiredTokens() {
        Instant now = Instant.now();
        repository.deleteAllExpiredSince(now);
    }
}
