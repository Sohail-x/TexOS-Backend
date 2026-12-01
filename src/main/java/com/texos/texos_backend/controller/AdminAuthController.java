package com.texos.texos_backend.controller;

import com.texos.texos_backend.dto.AdminLoginRequest;
import com.texos.texos_backend.service.AdminCredentials;
import com.texos.texos_backend.service.AuthCookieService;
import com.texos.texos_backend.service.JwtService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AdminCredentials adminCredentials;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthCookieService authCookieService;

    public AdminAuthController(
            AdminCredentials adminCredentials,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthCookieService authCookieService) {
        this.adminCredentials = adminCredentials;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authCookieService = authCookieService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AdminLoginRequest request) {
        if (!adminCredentials.matches(request.getUsername(), request.getPassword(), passwordEncoder)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid admin username or password"));
        }

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService.adminToken(
                                jwtService.generateAdminToken(request.getUsername())).toString())
                .body(Map.of("username", request.getUsername()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, authCookieService.clearAdminToken().toString())
                .build();
    }

    @GetMapping("/session")
    public ResponseEntity<Map<String, Object>> session(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "authenticated", true,
                "username", authentication.getName()));
    }
}
