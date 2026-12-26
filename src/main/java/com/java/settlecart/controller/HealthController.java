package com.java.settlecart.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.java.settlecart.dto.response.HealthResponse;

import java.time.Instant;

/**
 * First REST controller (the "waiter"):
 * Maps HTTP GET /api/health -> returns our immutable HealthResponse DTO.
 */
@RestController
@RequestMapping("/api/health")
@Tag(name = "Health", description = "Verify the SettleCart API is alive")
public class HealthController {

    @GetMapping
    @Operation(summary = "Check API liveness")
    public HealthResponse checkHealth() {
        return new HealthResponse("UP", "SettleCart", Instant.now());
    }
}
