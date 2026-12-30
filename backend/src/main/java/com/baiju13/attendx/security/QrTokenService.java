package com.baiju13.attendx.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class QrTokenService {

    private static final long QR_VALIDITY_SECONDS = 30;

    private final SecretKey key;

    public QrTokenService(@Value("${JWT_SECRET}") String secret) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64URL.decode(secret.replace('+', '-').replace('/', '_').replace("=", "")));
    }

    public record QrToken(String token, Instant expiresAt) {
    }

    public QrToken generate(UUID sessionId) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(QR_VALIDITY_SECONDS);
        String token = Jwts.builder()
                .subject(sessionId.toString())
                .claim("type", "QR")
                .claim("nonce", UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(key)
                .compact();
        return new QrToken(token, expiry);
    }

    public Claims parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        if (!"QR".equals(claims.get("type", String.class))) {
            throw new IllegalArgumentException("Not a QR token");
        }
        return claims;
    }
}

