package ru.alyospective.user.model;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Test
    void registerCreatesUser() {
        User user = User.register(
                UUID.randomUUID(), "student@example.com", "hash", "Ivan Ivanov", UserRole.STUDENT, CLOCK);

        assertThat(user.getEmail()).isEqualTo("student@example.com");
    }
    @Test
    void registerNormalizesEmail() {
        User user = User.register(
                UUID.randomUUID(), "  Student@Example.COM  ", "hash", "Ivan", UserRole.STUDENT, CLOCK);

        assertThat(user.getEmail()).isEqualTo("student@example.com");
    }

    @Test
    void registerThrowsWhenEmailIsNull() {
        assertThatThrownBy(() -> User.register(
                UUID.randomUUID(), null, "hash", "Ivan", UserRole.STUDENT, CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email cannot be null or empty"); 
    }

    @Test
    void registerThrowsWhenEmailIsEmpty() {
        assertThatThrownBy(() -> User.register(
                UUID.randomUUID(), "   ", "hash", "Ivan", UserRole.STUDENT, CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email cannot be null or empty");
    }

    @Test
    void registerThrowsWhenEmailIsTooLong() {
        String longEmail = "a".repeat(250) + "@example.com"; 
        
        assertThatThrownBy(() -> User.register(
                UUID.randomUUID(), longEmail, "hash", "Ivan", UserRole.STUDENT, CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email cannot exceed 254 characters");
    }

    @Test
    void registerThrowsWhenEmailFormatIsInvalid() {
        assertThatThrownBy(() -> User.register(
                UUID.randomUUID(), "invalid-email.com", "hash", "Ivan", UserRole.STUDENT, CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid email format");
    }
}



