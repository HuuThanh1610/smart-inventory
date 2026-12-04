package com.thanhnh.smartinventory.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    public static final String TOKEN_TYPE_ACCESS = "ACCESS";
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";

    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
    }

    public String generateAccessToken(AuthenticatedUser user) {
        return buildToken(user, TOKEN_TYPE_ACCESS, properties.getAccessExpirationMs());
    }

    public String generateRefreshToken(AuthenticatedUser user) {
        return buildToken(user, TOKEN_TYPE_REFRESH, properties.getRefreshExpirationMs());
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenType(Claims claims, String expectedType) {
        return expectedType.equals(claims.get("typ", String.class));
    }

    public UUID extractUserId(Claims claims) {
        return UUID.fromString(claims.getSubject());
    }

    private String buildToken(AuthenticatedUser user, String type, long ttlMs) {
        Instant now = Instant.now();
        Instant exp = now.plusMillis(ttlMs);
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("username", user.getUsername())
                .claim("role", user.getRole().name())
                .claim("typ", type)
                .claim("warehouses", user.getWarehouseIds().stream().map(UUID::toString).toList())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey())
                .compact();
    }

    private SecretKey signingKey() {
        byte[] bytes = decodeSecret(properties.getSecret());
        return Keys.hmacShaKeyFor(bytes);
    }

    private byte[] decodeSecret(String secret) {
        try {
            byte[] decoded = Decoders.BASE64.decode(secret);
            if (decoded.length >= 32) {
                return decoded;
            }
        } catch (RuntimeException ignored) {
            // fall through to raw UTF-8 secret
        }
        byte[] raw = secret.getBytes(StandardCharsets.UTF_8);
        if (raw.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes");
        }
        return raw;
    }

    @SuppressWarnings("unchecked")
    public List<String> extractWarehouseIds(Claims claims) {
        Object raw = claims.get("warehouses");
        if (raw instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }
}
