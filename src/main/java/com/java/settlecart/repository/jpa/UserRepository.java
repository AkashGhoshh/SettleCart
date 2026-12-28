package com.java.settlecart.repository.jpa;

import com.java.settlecart.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import com.java.settlecart.entity.Role;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);
}