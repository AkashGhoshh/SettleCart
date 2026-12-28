package com.java.settlecart.config;

import com.java.settlecart.entity.Role;
import com.java.settlecart.entity.User;
import com.java.settlecart.entity.Wallet;
import com.java.settlecart.repository.jpa.UserRepository;
import com.java.settlecart.repository.jpa.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/**
 * One-time, idempotent bootstrap for the single SUPER_ADMIN account.
 * Reads credentials strictly from environment variables (never hardcoded).
 * Safe under concurrent startups thanks to the PostgreSQL partial unique index
 * (uk_single_super_admin) enforced in V3__enforce_single_super_admin.sql.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SuperAdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    @Value("${BOOTSTRAP_SUPER_ADMIN_EMAIL:}")
    private String superAdminEmail;

    @Value("${BOOTSTRAP_SUPER_ADMIN_PASSWORD:}")
    private String superAdminPassword;

    @Value("${BOOTSTRAP_SUPER_ADMIN_NAME:Super Admin}")
    private String superAdminName;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.SUPER_ADMIN)) {
            log.debug("SUPER_ADMIN bootstrap skipped: account already exists");
            return;
        }

        if (superAdminEmail.isBlank() || superAdminPassword.isBlank()) {
            log.warn("No SUPER_ADMIN exists yet and BOOTSTRAP_SUPER_ADMIN_EMAIL/PASSWORD are not set; skipping bootstrap");
            return;
        }

        String normalizedEmail = superAdminEmail.trim().toLowerCase();
        if (!normalizedEmail.contains("@")) {
            throw new IllegalStateException("BOOTSTRAP_SUPER_ADMIN_EMAIL must be a valid email address");
        }

        int passwordBytes = superAdminPassword.getBytes(StandardCharsets.UTF_8).length;
        if (superAdminPassword.length() < 12 || passwordBytes > 72) {
            throw new IllegalStateException("BOOTSTRAP_SUPER_ADMIN_PASSWORD must be at least 12 chars and at most 72 UTF-8 bytes (BCrypt limit)");
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            log.warn("SUPER_ADMIN bootstrap skipped: configured email is already registered");
            return;
        }

        String displayName = superAdminName.isBlank() ? "Super Admin" : superAdminName.trim();

        // Catch DataIntegrityViolationException OUTSIDE the transaction so Spring can
        // roll back cleanly if two replicas race to insert the single SUPER_ADMIN.
        try {
            String userCode = transactionTemplate.execute(status -> {
                User superAdmin = User.builder()
                        .fullName(displayName)
                        .email(normalizedEmail)
                        .passwordHash(passwordEncoder.encode(superAdminPassword))
                        .role(Role.SUPER_ADMIN)
                        .build();
                superAdmin = userRepository.save(superAdmin);

                Wallet wallet = Wallet.builder()
                        .user(superAdmin)
                        .availableBalance(BigDecimal.ZERO)
                        .pendingBalance(BigDecimal.ZERO)
                        .currency("INR")
                        .build();
                walletRepository.save(wallet);

                return superAdmin.getUserCode();
            });
            log.info("Bootstrapped initial SUPER_ADMIN account userCode={}", userCode);
        } catch (DataIntegrityViolationException ex) {
            log.warn("SUPER_ADMIN bootstrap skipped due to concurrent creation or uniqueness conflict");
        }
    }
}
