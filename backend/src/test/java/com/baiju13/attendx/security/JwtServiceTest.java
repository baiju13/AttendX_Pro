package com.baiju13.attendx.security;

import com.baiju13.attendx.domain.Role;
import com.baiju13.attendx.domain.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private final String secret = Base64.getEncoder().encodeToString(new byte[64]);
    private final JwtService jwtService = new JwtService(secret, 1800000);

    private User userWithId(String email, Role role) throws Exception {
        User user = new User(email, "hash", role);
        var field = User.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(user, UUID.randomUUID());
        return user;
    }

    @Test
    void generatedTokenContainsUserIdAndRole() throws Exception {
        User user = userWithId("a@test.local", Role.TEACHER);
        String token = jwtService.generateToken(user);
        Claims claims = jwtService.parseClaims(token);
        assertEquals("a@test.local", claims.get("email", String.class));
        assertEquals("TEACHER", claims.get("role", String.class));
        assertNotNull(claims.getSubject());
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }

    @Test
    void tamperedTokenIsRejected() throws Exception {
        User user = userWithId("a@test.local", Role.STUDENT);
        String token = jwtService.generateToken(user);
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(Exception.class, () -> jwtService.parseClaims(tampered));
    }

    @Test
    void qrTokenHasTypeAndNonce() {
        QrTokenService qrService = new QrTokenService(secret);
        UUID sessionId = UUID.randomUUID();
        QrTokenService.QrToken qr = qrService.generate(sessionId);
        Claims claims = qrService.parse(qr.token());
        assertEquals(sessionId.toString(), claims.getSubject());
        assertEquals("QR", claims.get("type", String.class));
        assertNotNull(claims.get("nonce", String.class));
    }

    @Test
    void loginTokenIsNotAcceptedAsQrToken() throws Exception {
        QrTokenService qrService = new QrTokenService(secret);
        User user = userWithId("a@test.local", Role.STUDENT);
        String loginToken = jwtService.generateToken(user);
        assertThrows(Exception.class, () -> qrService.parse(loginToken));
    }
}

