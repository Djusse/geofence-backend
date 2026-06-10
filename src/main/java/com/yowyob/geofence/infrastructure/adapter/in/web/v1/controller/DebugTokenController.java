package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.domain.model.UserActionToken;
import com.yowyob.geofence.domain.model.UserActionTokenType;
import com.yowyob.geofence.domain.port.out.UserActionTokenPersistencePort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * TEMPORARY debug controller to diagnose token verification issues.
 * DELETE THIS FILE after debugging!
 */
@RestController
@RequestMapping("/v1/debug")
public class DebugTokenController {

    private final UserActionTokenPersistencePort tokenPersistence;

    public DebugTokenController(UserActionTokenPersistencePort tokenPersistence) {
        this.tokenPersistence = tokenPersistence;
    }

    @PostMapping("/check-token")
    public ResponseEntity<Map<String, Object>> checkToken(@RequestBody Map<String, String> body) {
        String rawToken = body.get("token");
        Map<String, Object> result = new HashMap<>();
        
        if (rawToken == null || rawToken.isBlank()) {
            result.put("error", "Token is null or blank");
            return ResponseEntity.badRequest().body(result);
        }

        try {
            // Calculate hash
            String trimmedToken = rawToken.trim();
            String hash = hashToken(trimmedToken);
            
            result.put("rawToken", rawToken);
            result.put("trimmedToken", trimmedToken);
            result.put("hash", hash);
            result.put("hashLength", hash.length());
            result.put("now", Instant.now().toString());
            
            // Try to find token
            var tokenOpt = tokenPersistence.findByHashAndType(hash, UserActionTokenType.EMAIL_VERIFICATION);
            
            if (tokenOpt.isPresent()) {
                UserActionToken token = tokenOpt.get();
                result.put("found", true);
                result.put("tokenId", token.id().toString());
                result.put("userId", token.userId().toString());
                result.put("expiresAt", token.expiresAt().toString());
                result.put("usedAt", token.usedAt() != null ? token.usedAt().toString() : null);
                result.put("createdAt", token.createdAt().toString());
                result.put("isExpired", token.isExpired());
                result.put("isUsed", token.isUsed());
                
                // Time difference
                long secondsUntilExpiry = token.expiresAt().getEpochSecond() - Instant.now().getEpochSecond();
                result.put("secondsUntilExpiry", secondsUntilExpiry);
                result.put("hoursUntilExpiry", secondsUntilExpiry / 3600.0);
            } else {
                result.put("found", false);
                result.put("message", "Token not found in database with this hash");
            }
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            result.put("error", e.getMessage());
            result.put("stackTrace", e.toString());
            return ResponseEntity.status(500).body(result);
        }
    }

    private static String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash token.", e);
        }
    }
}
