package com.re.ex.controller;

import com.re.ex.model.RefreshToken;
import com.re.ex.service.RefreshTokenService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RefreshTokenService refreshTokenService;

    public AuthController(RefreshTokenService refreshTokenService) {
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody Map<String, String> request) {
        String userId = request.get("userId");
        String deviceId = request.get("deviceId");

        if (userId == null || deviceId == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "userId and deviceId are required"));
        }

        refreshTokenService.revokeTokenByUserIdAndDeviceId(userId, deviceId);
        return ResponseEntity.ok(Map.of("message", "Logged out from device " + deviceId));
    }

    @PostMapping("/logoutAllDevices")
    public ResponseEntity<?> logoutAllDevices(@RequestBody Map<String, String> request) {
        String userId = request.get("userId");

        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "userId is required"));
        }

        refreshTokenService.revokeAllTokensByUserId(userId);
        return ResponseEntity.ok(Map.of("message", "Logged out from all devices"));
    }
}
