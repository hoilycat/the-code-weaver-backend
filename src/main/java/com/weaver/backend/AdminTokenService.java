package com.weaver.backend;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 로그인에 성공한 관리자에게 무작위 토큰을 발급하고, 이후 요청의 토큰을 확인한다.
 * 토큰은 메모리에만 있으므로 서버가 재시작되면 다시 로그인해야 한다.
 */
@Service
public class AdminTokenService {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(12);

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> expiresAtByToken = new ConcurrentHashMap<>();

    public String issue() {
        Instant now = Instant.now();
        expiresAtByToken.values().removeIf(expiresAt -> !expiresAt.isAfter(now));

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        expiresAtByToken.put(token, now.plus(TOKEN_LIFETIME));
        return token;
    }

    public boolean isValid(String token) {
        if (token == null) {
            return false;
        }
        Instant expiresAt = expiresAtByToken.get(token);
        return expiresAt != null && expiresAt.isAfter(Instant.now());
    }
}
