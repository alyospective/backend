package ru.alyospective.user.model;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import ru.alyospective.common.security.UserRole;

public class User {
    private UUID id;
    private String email;
    private String passwordHash;
    private String fullName;
    private UserRole role;
    private Instant createdAt;

    private User (
            UUID id, String email, String passwordHash, String fullName, UserRole role, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.createdAt = createdAt;
    }

    public static User register (
            UUID id, String email, String passwordHash, String fullName, UserRole role, Clock clock) {
        return new User(id, email, passwordHash, fullName, role, clock.instant());
    }

    public String getEmail() {
        return email;
    }
}
