package com.warehouse.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    private final SecretKey signingKey;

    @Value("${jwt.expiration}")
    private Long expiration;

    @Value("${jwt.staff-expiration}")
    private Long staffExpiration;

    @Value("${jwt.refresh-expiration}")
    private Long refreshExpiration;

    public JwtUtil(@Value("${jwt.secret:}") String secret, @Value("${server.address:127.0.0.1}") String address) {
        if (secret.isBlank()) {
            if (!"127.0.0.1".equals(address) && !"::1".equals(address)) {
                throw new IllegalStateException("JWT_SECRET must be set when binding to a non-loopback address");
            }
            signingKey = Jwts.SIG.HS256.key().build();
        } else {
            signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        }
    }

    public long accessLifetimeSeconds(String role) {
        return ("ADMIN".equals(role) || "COMPANY_STAFF".equals(role)
                ? Math.min(expiration, staffExpiration) : expiration) / 1000;
    }

    public String generateToken(Long userId, String username, String role, Integer version) {
        return issueToken(userId, username, role, version, accessLifetimeSeconds(role) * 1000, false);
    }

    public String generateRefreshToken(Long userId, String username, String role, Integer version) {
        return issueToken(userId, username, role, version, refreshExpiration, true);
    }

    private String issueToken(Long userId, String username, String role, Integer version, long ttl, boolean refresh) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .claim("credentialVersion", version == null ? 0 : version)
                .claim("refresh", refresh)
                .id(java.util.UUID.randomUUID().toString())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttl))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static int credentialVersion(Claims claims) {
        Integer version = claims.get("credentialVersion", Integer.class);
        return version == null ? 0 : version;
    }
}
