package com.texos.texos_backend.service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookieService {

    private final boolean secure;
    private final String sameSite;
    private final String domain;

    public AuthCookieService(
            @Value("${app.auth.cookie.secure:true}") boolean secure,
            @Value("${app.auth.cookie.same-site:Lax}") String sameSite,
            @Value("${app.auth.cookie.domain:}") String domain) {
        this.secure = secure;
        this.sameSite = sameSite;
        this.domain = domain == null ? "" : domain.trim();
    }

    public ResponseCookie ownerToken(String token) {
        return build("texos_owner_token", token, "/", JwtService.OWNER_TOKEN_LIFETIME);
    }

    public ResponseCookie adminToken(String token) {
        return build("texos_admin_token", token, "/api/admin", JwtService.ADMIN_TOKEN_LIFETIME);
    }

    public ResponseCookie clearOwnerToken() {
        return build("texos_owner_token", "", "/", Duration.ZERO);
    }

    public ResponseCookie clearAdminToken() {
        return build("texos_admin_token", "", "/api/admin", Duration.ZERO);
    }

    private ResponseCookie build(String name, String value, String path, Duration maxAge) {
        ResponseCookie.ResponseCookieBuilder cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(path)
                .maxAge(maxAge);
        if (!domain.isBlank()) {
            cookie.domain(domain);
        }
        return cookie.build();
    }
}
