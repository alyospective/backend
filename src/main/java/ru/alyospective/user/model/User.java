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
    private Instant createdAt;

    private User(
            UUID id, String email, String passwordHash, String fullName, UserRole role, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.createdAt = createdAt;
    }

    public static User register(
            UUID id, String email, String passwordHash, String fullName, UserRole role, Clock clock) {
        return new User(id, normalizeEmail(email), passwordHash, fullName, role, clock.instant());
    }

    public String getEmail() {
        return email;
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
