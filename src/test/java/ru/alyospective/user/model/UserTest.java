package ru.alyospective.user.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ru.alyospective.common.security.UserRole;

class UserTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC);

    private static User student() {
        return User.register(
                UUID.randomUUID(),
                "student@example.com",
                "hash",
                "Ivan Ivanov",
                UserRole.STUDENT,
                CLOCK);
    }

    // ==========================================
    // REGISTRATION AND VALIDATION TESTS
    // ==========================================

    @Test
    void registerCreatesUser() {
        User user =
                User.register(
                        UUID.randomUUID(),
                        "student@example.com",
                        "hash",
                        "Ivan Ivanov",
                        UserRole.STUDENT,
                        CLOCK);

        assertThat(user.getEmail()).isEqualTo("student@example.com");
        assertThat(user.getFullName()).isEqualTo("Ivan Ivanov");
        assertThat(user.getRole()).isEqualTo(UserRole.STUDENT);
        assertThat(user.getCreatedAt()).isEqualTo(CLOCK.instant());
    }

    @Test
    void registerNormalizesEmail() {
        User user =
                User.register(
                        UUID.randomUUID(),
                        "  Student@Example.COM  ",
                        "hash",
                        "Ivan",
                        UserRole.STUDENT,
                        CLOCK);

        assertThat(user.getEmail()).isEqualTo("student@example.com");
    }

    @Test
    void registerThrowsWhenEmailIsNull() {
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        null,
                                        "hash",
                                        "Ivan",
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email cannot be null or empty");
    }

    @Test
    void registerThrowsWhenEmailIsEmpty() {
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        "   ",
                                        "hash",
                                        "Ivan",
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email cannot be null or empty");
    }

    @Test
    void registerThrowsWhenEmailIsTooLong() {
        String longEmail = "a".repeat(250) + "@example.com";

        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        longEmail,
                                        "hash",
                                        "Ivan",
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email cannot exceed 254 characters");
    }

    @Test
    void registerThrowsWhenEmailFormatIsInvalid() {
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        "invalid-email.com",
                                        "hash",
                                        "Ivan",
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("invalid email format");
    }

    @Test
    void registerThrowsWhenFullNameIsEmptyOrTooLong() {
        // Verify blank name
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        "test@example.com",
                                        "hash",
                                        "   ",
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("name cannot be null or empty");

        // Verify too-long name
        String longName = "A".repeat(201);
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        "test@example.com",
                                        "hash",
                                        longName,
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("name cannot exceed 200 characters");
    }

    @Test
    void registerThrowsWhenPasswordHashIsInvalid() {
        // Blank password
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        "test@example.com",
                                        " ",
                                        "Ivan",
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("password hash cannot be null or empty");

        // Too-long password
        String longHash = "a".repeat(256);
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        "test@example.com",
                                        longHash,
                                        "Ivan",
                                        UserRole.STUDENT,
                                        CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("password hash cannot exceed 255 characters");
    }

    @Test
    void registerThrowsWhenRoleIsNull() {
        assertThatThrownBy(
                        () ->
                                User.register(
                                        UUID.randomUUID(),
                                        "test@example.com",
                                        "hash",
                                        "Ivan",
                                        null,
                                        CLOCK))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("role cannot be null");
    }

    // ==========================================
    // STATUS TESTS (ACTIVE / BLOCKED)
    // ==========================================

    @Test
    void registerCreatesActiveUser() {
        User user = student();

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void shouldBlockAndUnblockUser() {
        User user = student();

        // Block
        user.block();
        assertThat(user.getStatus()).isEqualTo(UserStatus.BLOCKED);
        assertThat(user.isActive()).isFalse();

        // Unblock
        user.unblock();
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void shouldThrowWhenBlockingAlreadyBlockedUser() {
        User user = student();
        user.block();

        assertThatThrownBy(user::block)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("user is already blocked");
    }

    @Test
    void shouldThrowWhenUnblockingActiveUser() {
        User user = student();

        assertThatThrownBy(user::unblock)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("user is already active");
    }

    // ==========================================
    // assertActive() AND rename() TESTS
    // ==========================================

    @Test
    void assertActiveShouldNotThrowForActiveUser() {
        User user = student();
        // Use assertThatCode to verify that NO exception is thrown
        assertThatCode(user::assertActive).doesNotThrowAnyException();
    }

    @Test
    void assertActiveShouldThrowForBlockedUser() {
        User user = student();
        user.block();

        assertThatThrownBy(user::assertActive)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("user is blocked");
    }

    @Test
    void activeUserCanBeRenamed() {
        User user = student();
        user.rename("  Petr Petrov  ");

        assertThat(user.getFullName()).isEqualTo("Petr Petrov"); // Verify trim
    }

    @Test
    void blockedUserCannotBeRenamed() {
        User user = student();
        user.block();

        assertThatThrownBy(() -> user.rename("Petr Petrov"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("user is blocked");
    }

    // ==========================================
    // NEW TESTS: CONSENT
    // ==========================================

    @Test
    void acceptConsentSavesVersionAndTime() {
        User user = student();

        // Before accepting consent
        assertThat(user.hasAcceptedConsent()).isFalse();
        assertThat(user.getConsentVersion()).isNull();
        assertThat(user.getConsentAcceptedAt()).isNull();

        // Accept consent
        user.acceptConsent("v1", CLOCK);

        // After accepting
        assertThat(user.hasAcceptedConsent()).isTrue();
        assertThat(user.getConsentVersion()).isEqualTo("v1");
        assertThat(user.getConsentAcceptedAt()).isEqualTo(CLOCK.instant());
    }

    @Test
    void acceptConsentThrowsWhenVersionIsInvalid() {
        User user = student();

        // Blank version
        assertThatThrownBy(() -> user.acceptConsent(" ", CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("consent version cannot be null or empty");

        // Too-long version
        String longVersion = "a".repeat(21);
        assertThatThrownBy(() -> user.acceptConsent(longVersion, CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("consent version cannot exceed 20 characters");
    }

    @Test
    void blockedUserCannotAcceptConsent() {
        User user = student();
        user.block();

        assertThatThrownBy(() -> user.acceptConsent("v1", CLOCK))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("user is blocked");
    }

    // ==========================================
    // NEW TESTS: EMAIL CHANGE
    // ==========================================

    @Test
    void changeEmailNormalizesAddress() {
        User user = student();
        user.changeEmail(" NEW@Example.com ");

        assertThat(user.getEmail()).isEqualTo("new@example.com");
    }

    @Test
    void changeEmailThrowsForInvalidFormat() {
        User user = student();

        assertThatThrownBy(() -> user.changeEmail("invalid-email"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("invalid email format");
    }

    @Test
    void blockedUserCannotChangeEmail() {
        User user = student();
        user.block();

        assertThatThrownBy(() -> user.changeEmail("new@example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("user is blocked");
    }

    // ==========================================
    // NEW TESTS: PASSWORD CHANGE
    // ==========================================

    @Test
    void changePasswordHashUpdatesHash() {
        User user = student();
        user.changePasswordHash("new-hash");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void changePasswordHashThrowsForInvalidInput() {
        User user = student();

        // Blank password
        assertThatThrownBy(() -> user.changePasswordHash(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("password hash cannot be null or empty");

        // Too long
        String longHash = "a".repeat(256);
        assertThatThrownBy(() -> user.changePasswordHash(longHash))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("password hash cannot exceed 255 characters");
    }

    @Test
    void blockedUserCannotChangePassword() {
        User user = student();
        user.block();

        assertThatThrownBy(() -> user.changePasswordHash("new-hash"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("user is blocked");
    }

    // ==========================================
    // NEW TESTS: ROLE CHANGE
    // ==========================================

    @Test
    void changeRoleUpdatesRole() {
        User user = student();
        user.changeRole(UserRole.ADVISOR);

        assertThat(user.getRole()).isEqualTo(UserRole.ADVISOR);
    }

    @Test
    void changeRoleThrowsForNull() {
        User user = student();

        assertThatThrownBy(() -> user.changeRole(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("role cannot be null");
    }
}
