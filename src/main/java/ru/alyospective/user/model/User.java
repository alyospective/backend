package ru.alyospective.user.model;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import ru.alyospective.common.security.UserRole;
import ru.alyospective.common.util.StringNormalizer;

public class User {
    private static final Pattern EMAIL_PATTERN = 
        Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private UUID id;
    private String email;
    private String passwordHash;
    private String fullName;
    private UserRole role;
    private UserStatus status;
    private Instant createdAt;

    private User(
            UUID id, String email, String passwordHash, String fullName, UserRole role, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.status = UserStatus.ACTIVE;
        this.createdAt = createdAt;
    }

    public static User register(
            UUID id, String email, String passwordHash, String fullName, UserRole role, Clock clock) {
        return new User(id, normalizeEmail(email), passwordHash, normalizeFullName(fullName), role, clock.instant());
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public UserRole getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }


    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }

    public void assertActive() {
        if (!isActive()) {
            throw new IllegalStateException("User is blocked");
        }
    }

    public void block() {
        if (this.status == UserStatus.BLOCKED) {
            throw new IllegalStateException("User is already blocked");
        }
        this.status = UserStatus.BLOCKED;
    }

    public void unblock() {
        if (this.status == UserStatus.ACTIVE) {
            throw new IllegalStateException("User is already active");
        }
        this.status = UserStatus.ACTIVE;
    }

    public void rename(String fullName) {
        assertActive();
        this.fullName = normalizeFullName(fullName);
    }


    public static String normalizeFullName(String fullName) {
        String normalized = StringNormalizer.normalize(fullName);
        if (normalized == null || normalized.isBlank()) {
            throw new IllegalArgumentException("Name cannot be null or empty");
        }
        if (normalized.length() > 200) {
            throw new IllegalArgumentException("Name cannot exceed 200 characters");
        }
        return normalized;
    }    

    public static String normalizeEmail(String email) {
        String normalized = StringNormalizer.normalizeEmail(email);
        if (normalized == null || normalized.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or empty");
        }
        if (normalized.length() > 254) {
            throw new IllegalArgumentException("Email cannot exceed 254 characters");
        }
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid email format");
        }

        return normalized;
    }

}
