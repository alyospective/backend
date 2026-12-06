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
            UUID.randomUUID(), "student@example.com", "hash", "Ivan Ivanov", UserRole.STUDENT, CLOCK);
    }

    // ==========================================
    // ТЕСТЫ НА РЕГИСТРАЦИЮ И ВАЛИДАЦИЮ
    // ==========================================

    @Test
    void registerCreatesUser() {
        User user = User.register(
                UUID.randomUUID(), "student@example.com", "hash", "Ivan Ivanov", UserRole.STUDENT, CLOCK);

        assertThat(user.getEmail()).isEqualTo("student@example.com");
        assertThat(user.getFullName()).isEqualTo("Ivan Ivanov");
        assertThat(user.getRole()).isEqualTo(UserRole.STUDENT);
        assertThat(user.getCreatedAt()).isEqualTo(CLOCK.instant());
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

    @Test
    void registerThrowsWhenFullNameIsEmptyOrTooLong() {
        // Проверка на пустое имя
        assertThatThrownBy(() -> User.register(
                UUID.randomUUID(), "test@example.com", "hash", "   ", UserRole.STUDENT, CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Name cannot be null or empty");

        // Проверка на слишком длинное имя
        String longName = "A".repeat(201);
        assertThatThrownBy(() -> User.register(
                UUID.randomUUID(), "test@example.com", "hash", longName, UserRole.STUDENT, CLOCK))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Name cannot exceed 200 characters");
    }

    // ==========================================
    // ТЕСТЫ СТАТУСОВ (ACTIVE / BLOCKED)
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
        
        // Блокируем
        user.block();
        assertThat(user.getStatus()).isEqualTo(UserStatus.BLOCKED);
        assertThat(user.isActive()).isFalse();

        // Разблокируем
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
                .hasMessage("User is already blocked");
    }

    @Test
    void shouldThrowWhenUnblockingActiveUser() {
        User user = student();

        assertThatThrownBy(user::unblock)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("User is already active");
    }

    // ==========================================
    // ТЕСТЫ НА assertActive() И rename()
    // ==========================================

    @Test
    void assertActiveShouldNotThrowForActiveUser() {
        User user = student();
        // Используем assertThatCode, чтобы проверить, что исключения НЕТ
        assertThatCode(user::assertActive).doesNotThrowAnyException();
    }

    @Test
    void assertActiveShouldThrowForBlockedUser() {
        User user = student();
        user.block();

        assertThatThrownBy(user::assertActive)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("User is blocked");
    }

    @Test
    void activeUserCanBeRenamed() {
        User user = student();
        user.rename("  Petr Petrov  ");

        assertThat(user.getFullName()).isEqualTo("Petr Petrov"); // Проверяем trim
    }

    @Test
    void blockedUserCannotBeRenamed() {
        User user = student();
        user.block();

        assertThatThrownBy(() -> user.rename("Petr Petrov"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("User is blocked");
    }
}