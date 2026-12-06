package ru.alyospective.user.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import ru.alyospective.common.security.UserRole;
import ru.alyospective.common.util.StringNormalizer;

@Entity
@Table(name = "users", schema = "users")
public class User {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "consent_accepted_at")
    private Instant consentAcceptedAt;

    @Column(name = "consent_version", length = 20)
    private String consentVersion;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected User() {}

    private User(
            UUID id,
            String email,
            String passwordHash,
            String fullName,
            UserRole role,
            Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.email = normalizeEmail(email);
        this.passwordHash = validatePasswordHash(passwordHash);
        this.fullName = normalizeFullName(fullName);
        this.role = Objects.requireNonNull(role, "role cannot be null");
        this.status = UserStatus.ACTIVE;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
    }

    public static User register(
            UUID id,
            String email,
            String passwordHash,
            String fullName,
            UserRole role,
            Clock clock) {
        Objects.requireNonNull(clock, "clock cannot be null");
        return new User(id, email, passwordHash, fullName, role, clock.instant());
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

    public Instant getConsentAcceptedAt() {
        return consentAcceptedAt;
    }

    public String getConsentVersion() {
        return consentVersion;
    }

    public Long getVersion() {
        return version;
    }

    public boolean hasAcceptedConsent() {
        return consentAcceptedAt != null;
    }

    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }

    public void assertActive() {
        if (!isActive()) {
            throw new IllegalStateException("user is blocked");
        }
    }

    public void block() {
        if (this.status == UserStatus.BLOCKED) {
            throw new IllegalStateException("user is already blocked");
        }
        this.status = UserStatus.BLOCKED;
    }

    public void unblock() {
        if (this.status == UserStatus.ACTIVE) {
            throw new IllegalStateException("user is already active");
        }
        this.status = UserStatus.ACTIVE;
    }

    public void acceptConsent(String consentVersion, Clock clock) {
        assertActive();
        Objects.requireNonNull(clock, "clock cannot be null");
        String normalized = StringNormalizer.normalize(consentVersion);
        if (normalized == null || normalized.isBlank()) {
            throw new IllegalArgumentException("consent version cannot be null or empty");
        }
        if (normalized.length() > 20) {
            throw new IllegalArgumentException("consent version cannot exceed 20 characters");
        }
        this.consentVersion = normalized;
        this.consentAcceptedAt = clock.instant();
    }

    public void changeEmail(String email) {
        assertActive();
        this.email = normalizeEmail(email);
    }

    public void changePasswordHash(String passwordHash) {
        assertActive();
        this.passwordHash = validatePasswordHash(passwordHash);
    }

    public void changeRole(UserRole role) {
        Objects.requireNonNull(role, "role cannot be null");
        this.role = role;
    }

    public void rename(String fullName) {
        assertActive();
        this.fullName = normalizeFullName(fullName);
    }

    private static String validatePasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("password hash cannot be null or empty");
        }
        if (passwordHash.length() > 255) {
            throw new IllegalArgumentException("password hash cannot exceed 255 characters");
        }
        return passwordHash;
    }

    private static String normalizeFullName(String fullName) {
        String normalized = StringNormalizer.normalize(fullName);
        if (normalized == null || normalized.isEmpty()) {
            throw new IllegalArgumentException("name cannot be null or empty");
        }
        if (normalized.length() > 200) {
            throw new IllegalArgumentException("name cannot exceed 200 characters");
        }
        return normalized;
    }

    public static String normalizeEmail(String email) {
        String normalized = StringNormalizer.normalizeEmail(email);
        if (normalized == null || normalized.isEmpty()) {
            throw new IllegalArgumentException("email cannot be null or empty");
        }
        if (normalized.length() > 254) {
            throw new IllegalArgumentException("email cannot exceed 254 characters");
        }
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("invalid email format");
        }

        return normalized;
    }
}
