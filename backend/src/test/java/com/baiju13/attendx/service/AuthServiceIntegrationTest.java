package com.baiju13.attendx.service;

import com.baiju13.attendx.dto.LoginRequest;
import com.baiju13.attendx.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AuthServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Test
    void registerThenLoginWorks() {
        String email = "test-" + UUID.randomUUID() + "@attendx.local";
        String roll = "R" + UUID.randomUUID().toString().substring(0, 8);
        var registered = authService.register(
                new RegisterRequest(email, "password123", "Test User", roll));
        assertEquals(email, registered.email());
        assertNotNull(registered.accessToken());
        assertNotNull(registered.refreshToken());

        var loggedIn = authService.login(new LoginRequest(email, "password123"));
        assertEquals(registered.userId(), loggedIn.userId());
    }

    @Test
    void wrongPasswordIsRejected() {
        String email = "test-" + UUID.randomUUID() + "@attendx.local";
        String roll = "R" + UUID.randomUUID().toString().substring(0, 8);
        authService.register(new RegisterRequest(email, "password123", "Test User", roll));
        assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest(email, "wrongpassword")));
    }

    @Test
    void duplicateEmailIsRejected() {
        String email = "test-" + UUID.randomUUID() + "@attendx.local";
        String roll1 = "R" + UUID.randomUUID().toString().substring(0, 8);
        String roll2 = "R" + UUID.randomUUID().toString().substring(0, 8);
        authService.register(new RegisterRequest(email, "password123", "Test User", roll1));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(new RegisterRequest(email, "password123", "Other User", roll2)));
        assertEquals(409, ex.getStatusCode().value());
    }
}
