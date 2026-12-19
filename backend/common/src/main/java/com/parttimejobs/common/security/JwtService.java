package com.parttimejobs.common.security;

import com.parttimejobs.common.model.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Stateless JWT helper. Tokens carry everything the other services need:
 * {@code uid}, {@code role} and {@code name}. job-service and
 * application-service validate tokens locally instead of calling auth-service
 * on every request.
 */
public class JwtService {

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtService(String secret, long expirationMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(Long userId, String name, String email, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("uid", userId)
                .claim("role", role.name())
                .claim("name", name)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    public AuthUser parse(String token) {
        Claims claims = parseClaims(token);
        Number uid = (Number) claims.get("uid");
        String name = claims.get("name", String.class);
        String role = claims.get("role", String.class);
        if (role == null) {
            throw new IllegalArgumentException("Token has no role claim");
        }
        return new AuthUser(
                uid != null ? uid.longValue() : null,
                name,
                claims.getSubject(),
                Role.valueOf(role)
        );
    }

    public long getExpirationMinutes() {
        return expirationMinutes;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
