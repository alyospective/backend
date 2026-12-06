package ru.alyospective.user.model;

import org.junit.jupiter.api.Test;

import ru.alyospective.common.security.UserRole;

import java.time.Clock;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class SupervisorProfileTest {

    private static final Clock CLOCK = Clock.systemUTC();

    private static User user(UserRole role) {
        return User.register(UUID.randomUUID(), "u@example.com", "hash", "Ivan Ivanov", role, CLOCK);
    }

    // --- create для ADVISOR ---
    @Test
    void create_acceptsAdvisor() {
        User advisor = user(UserRole.ADVISOR);
        SupervisorProfile p = SupervisorProfile.create(advisor);

        assertThat(p.getUserId()).isEqualTo(advisor.getId());
        assertThat(p.getRole()).isEqualTo(UserRole.ADVISOR);
        assertThat(p.getAbout()).isNull();
        assertThat(p.getGithubUrl()).isNull();
        assertThat(p.getContact()).isNull();
    }

    // --- create для STUDENT ---
    @Test
    void create_rejectsStudentRole() {
        User student = user(UserRole.STUDENT);

        assertThatThrownBy(() -> SupervisorProfile.create(student))
                .isInstanceOf(IllegalStateException.class);
    }

    // --- create(null) ---
    @Test
    void create_rejectsNullUser() {
        assertThatThrownBy(() -> SupervisorProfile.create(null))
                .isInstanceOf(NullPointerException.class);
    }

    // --- update: trim, пустое -> null ---
    @Test
    void update_trimsAndNullifiesOptionalFields() {
        SupervisorProfile p = SupervisorProfile.create(user(UserRole.ADVISOR));

        p.update("  about me  ",
                 "  https://github.com/x  ",
                 "  @ivan  ");

        assertThat(p.getAbout()).isEqualTo("about me");
        assertThat(p.getGithubUrl()).isEqualTo("https://github.com/x");
        assertThat(p.getContact()).isEqualTo("@ivan");
    }

    @Test
    void update_blankFieldsBecomeNull() {
        SupervisorProfile p = SupervisorProfile.create(user(UserRole.ADVISOR));

        p.update("   ", "   ", "   ");

        assertThat(p.getAbout()).isNull();
        assertThat(p.getGithubUrl()).isNull();
        assertThat(p.getContact()).isNull();
    }

    @Test
    void update_nullFieldsStayNull() {
        SupervisorProfile p = SupervisorProfile.create(user(UserRole.ADVISOR));

        p.update(null, null, null);

        assertThat(p.getAbout()).isNull();
        assertThat(p.getGithubUrl()).isNull();
        assertThat(p.getContact()).isNull();
    }

    // --- лимиты ---
    @Test
    void update_rejectsTooLongAbout() {
        SupervisorProfile p = SupervisorProfile.create(user(UserRole.ADVISOR));
        String longAbout = "a".repeat(SupervisorProfile.MAX_ABOUT + 1);

        assertThatThrownBy(() -> p.update(longAbout, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void update_rejectsTooLongGithubUrl() {
        SupervisorProfile p = SupervisorProfile.create(user(UserRole.ADVISOR));
        String longUrl = "a".repeat(SupervisorProfile.MAX_URL + 1);

        assertThatThrownBy(() -> p.update(null, longUrl, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void update_rejectsTooLongContact() {
        SupervisorProfile p = SupervisorProfile.create(user(UserRole.ADVISOR));
        String longContact = "a".repeat(SupervisorProfile.MAX_CONTACT + 1);

        assertThatThrownBy(() -> p.update(null, null, longContact))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- граничные значения (ровно лимит) ---
    @Test
    void update_acceptsFieldAtExactLimit() {
        SupervisorProfile p = SupervisorProfile.create(user(UserRole.ADVISOR));
        String exactAbout = "a".repeat(SupervisorProfile.MAX_ABOUT);
        String exactUrl = "b".repeat(SupervisorProfile.MAX_URL);
        String exactContact = "c".repeat(SupervisorProfile.MAX_CONTACT);

        p.update(exactAbout, exactUrl, exactContact);

        assertThat(p.getAbout()).hasSize(SupervisorProfile.MAX_ABOUT);
        assertThat(p.getGithubUrl()).hasSize(SupervisorProfile.MAX_URL);
        assertThat(p.getContact()).hasSize(SupervisorProfile.MAX_CONTACT);
    }
}
