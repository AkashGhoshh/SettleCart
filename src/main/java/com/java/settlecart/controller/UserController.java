package com.java.settlecart.controller;

import com.java.settlecart.dto.response.UserResponse;
import com.java.settlecart.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Authenticated user profile endpoints")
public class UserController {

    private final AuthService authService;

    @GetMapping("/me")
    @Operation(summary = "Get the currently logged-in user's profile")
    public UserResponse me(@AuthenticationPrincipal UUID userId) {
        return authService.getCurrentUser(userId);
    }
}