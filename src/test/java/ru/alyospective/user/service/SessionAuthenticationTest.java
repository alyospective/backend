package ru.alyospective.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.DisabledException;
import ru.alyospective.common.security.UserRole;

class SessionAuthenticationTest {

    @Test
    void usesUserIdAsNameAndDropsPasswordHash() {
        UUID userId = UUID.randomUUID();
        var authentication =
                SessionAuthentication.of(new UserPrincipal(userId, "hash", UserRole.STUDENT, true));
        assertThat(authentication.getName()).isEqualTo(userId.toString());
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal())
                .isInstanceOfSatisfying(
                        UserPrincipal.class,
                        principal -> assertThat(principal.getPassword()).isNull());
    }

    @Test
    void rejectsDisabledUser() {
        var principal = new UserPrincipal(UUID.randomUUID(), "hash", UserRole.STUDENT, false);
        assertThatThrownBy(() -> SessionAuthentication.of(principal))
                .isInstanceOf(DisabledException.class);
    }
}
