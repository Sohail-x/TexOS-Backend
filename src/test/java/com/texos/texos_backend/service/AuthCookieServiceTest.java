package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AuthCookieServiceTest {

    @Test
    void ownerAndAdminCookiesHaveSeparatePathsAndHttpOnlySecurityAttributes() {
        AuthCookieService cookies = new AuthCookieService(true, "Lax", ".texos.co.in");

        String ownerCookie = cookies.ownerToken("owner-jwt").toString();
        String adminCookie = cookies.adminToken("admin-jwt").toString();

        assertTrue(ownerCookie.contains("Path=/;"));
        assertTrue(ownerCookie.contains("Max-Age=86400"));
        assertTrue(ownerCookie.contains("HttpOnly"));
        assertTrue(ownerCookie.contains("Secure"));
        assertTrue(ownerCookie.contains("SameSite=Lax"));
        assertTrue(ownerCookie.contains("Domain=.texos.co.in"));
        assertTrue(adminCookie.contains("Path=/api/admin;"));
        assertTrue(adminCookie.contains("Max-Age=28800"));
        assertTrue(adminCookie.contains("HttpOnly"));
    }

    @Test
    void clearCookiesUseTheirOriginalPathsAndZeroMaxAge() {
        AuthCookieService cookies = new AuthCookieService(true, "Lax", "");

        assertTrue(cookies.clearOwnerToken().toString().contains("Path=/;"));
        assertTrue(cookies.clearOwnerToken().toString().contains("Max-Age=0"));
        assertTrue(cookies.clearAdminToken().toString().contains("Path=/api/admin;"));
        assertTrue(cookies.clearAdminToken().toString().contains("Max-Age=0"));
    }
}
