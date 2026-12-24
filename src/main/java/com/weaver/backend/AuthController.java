package com.weaver.backend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Value("${admin.password}")
    private String adminPassword;

    private final AdminTokenService adminTokenService;

    public AuthController(AdminTokenService adminTokenService) {
        this.adminTokenService = adminTokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
        String inputPassword = credentials.get("password");
        if (matchesAdminPassword(inputPassword)) {
            return ResponseEntity.ok(Map.of("token", adminTokenService.issue()));
        }
        return ResponseEntity.status(401).body("비밀번호가 틀렸습니다.");
    }

    // MY_ADMIN_PASSWORD가 설정되지 않았으면 어떤 비밀번호로도 로그인할 수 없다.
    private boolean matchesAdminPassword(String inputPassword) {
        if (inputPassword == null || adminPassword.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                adminPassword.getBytes(StandardCharsets.UTF_8),
                inputPassword.getBytes(StandardCharsets.UTF_8));
    }
}
