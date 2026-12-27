package com.java.settlecart.security;

import com.java.settlecart.entity.Role;
import com.java.settlecart.entity.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    // Fresh 32-byte test key (never reuse a prod secret)
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(new byte[32]);

    private final JwtService jwtService = new JwtService(TEST_SECRET, 900, 604800);

    private User sampleUser() {
        return User.builder()
                .id(UUID.randomUUID())
                .userCode("VEN-1234ABCD")
                .fullName("Test User")
                .email("test@settlecart.com")
                .passwordHash("hashed")
                .role(Role.VENDOR)
                .build();
    }

    @Test
    void accessTokenContainsExpectedUserIdAndRole() {
        User user = sampleUser();
        String token = jwtService.generateAccessToken(user);

        assertTrue(jwtService.isValidOfType(token, JwtService.TYPE_ACCESS));
        Claims claims = jwtService.parseAndValidate(token);
        assertEquals(user.getId(), jwtService.extractUserId(claims));
        assertEquals("VEN-1234ABCD", jwtService.extractUserCode(claims));
        assertEquals(Role.VENDOR, jwtService.extractRole(claims));
    }

    @Test
    void refreshTokenIsRejectedAsAccessToken() {
        String refresh = jwtService.generateRefreshToken(sampleUser());
        assertFalse(jwtService.isValidOfType(refresh, JwtService.TYPE_ACCESS));
        assertTrue(jwtService.isValidOfType(refresh, JwtService.TYPE_REFRESH));
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateAccessToken(sampleUser());
        char last = token.charAt(token.length() - 1);
        String tampered = token.substring(0, token.length() - 1) + (last == 'a' ? 'b' : 'a');

        assertFalse(jwtService.isValidOfType(tampered, JwtService.TYPE_ACCESS));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService expiredJwtService = new JwtService(TEST_SECRET, -1, -1);
        String expired = expiredJwtService.generateAccessToken(sampleUser());

        assertFalse(jwtService.isValidOfType(expired, JwtService.TYPE_ACCESS));
    }
}