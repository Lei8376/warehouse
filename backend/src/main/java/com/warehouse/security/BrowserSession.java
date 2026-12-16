package com.warehouse.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class BrowserSession {
    private static final String COOKIE = "warehouse_session";
    private final boolean secure;

    public BrowserSession(@Value("${warehouse.security.secure-cookie:true}") boolean secure) {
        this.secure = secure;
    }

    public void start(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(token).build().toString());
    }

    public void clear(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie("").maxAge(0).build().toString());
    }

    private ResponseCookie.ResponseCookieBuilder cookie(String token) {
        return ResponseCookie.from(secure ? "__Host-" + COOKIE : COOKIE, token)
                .path("/").httpOnly(true).secure(secure).sameSite("Strict");
    }

    public String token(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return cookieToken(request);
    }

    public String cookieToken(HttpServletRequest request) {
        if (request.getCookies() != null) {
            String name = secure ? "__Host-" + COOKIE : COOKIE;
            for (var cookie : request.getCookies()) {
                if (name.equals(cookie.getName())) return cookie.getValue();
            }
        }
        return null;
    }
}
