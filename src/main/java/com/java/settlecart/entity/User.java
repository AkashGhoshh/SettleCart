package com.java.settlecart.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(name = "uk_users_email", columnNames = "email"),
        @UniqueConstraint(name = "uk_users_user_code", columnNames = "user_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_code", nullable = false, updatable = false, length = 20)
    private String userCode;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
        if (this.email != null) {
            this.email = this.email.trim().toLowerCase();
        }
        if (this.userCode == null) {
            this.userCode = generateUserCode();
        }
    }

    private String generateUserCode() {
        String shortHex = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 8)
                .toUpperCase();
        String prefix = switch (this.role) {
            case CUSTOMER -> "CUS";
            case VENDOR -> "VEN";
            case ADMIN -> "ADM";
            case SUPER_ADMIN -> "SUP";
        };
        return prefix + "-" + shortHex;
    }
}