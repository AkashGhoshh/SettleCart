package com.java.settlecart.dto.response;

import com.java.settlecart.entity.Role;
import com.java.settlecart.entity.User;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String userCode,
        String fullName,
        String email,
        Role role,
        Instant createdAt) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUserCode(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt());
    }
}