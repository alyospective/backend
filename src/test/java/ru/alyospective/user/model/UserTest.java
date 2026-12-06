package ru.alyospective.user.model;

import static org.assertj.core.api.Assertions.assertThat;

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
}
