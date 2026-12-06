package ru.alyospective.user.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import ru.alyospective.common.security.UserRole;

class StudentProfileTest {

    private static final Clock CLOCK = Clock.systemUTC();

    private static User user(UserRole role) {
        return User.register(UUID.randomUUID(), "u@example.com", "hash", "Ivan Ivanov", role, CLOCK);
    }

    // --- допустимые курсы ---
    @ParameterizedTest
    @ValueSource(ints = {1, 3, 6})
    void create_acceptsValidCourses(int course) {
        User u = user(UserRole.STUDENT);
        StudentProfile p = StudentProfile.create(u, course, "Computer Science");

        assertThat(p.getCourse()).isEqualTo(course);
        assertThat(p.getUserId()).isEqualTo(u.getId());
        assertThat(p.getRole()).isEqualTo(UserRole.STUDENT);
        assertThat(p.getDirection()).isEqualTo("Computer Science");
    }

    // --- недопустимые курсы ---
    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 7})
    void create_rejectsInvalidCourses(int course) {
        User u = user(UserRole.STUDENT);
        assertThatThrownBy(() -> StudentProfile.create(u, course, "Computer Science"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- не та роль ---
    @Test
    void create_rejectsNonStudentRole() {
        User advisor = user(UserRole.ADVISOR);
        assertThatThrownBy(() -> StudentProfile.create(advisor, 1, "Computer Science"))
                .isInstanceOf(IllegalStateException.class);
    }

    // --- пустое направление ---
    @Test
    void create_rejectsBlankDirection() {
        User u = user(UserRole.STUDENT);
        assertThatThrownBy(() -> StudentProfile.create(u, 1, " "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- update: меняет поля и обрезает пробелы, пустое -> null ---
    @Test
    void update_trimsAndNullifiesOptionalFields() {
        User u = user(UserRole.STUDENT);
        StudentProfile p = StudentProfile.create(u, 1, "CS");

        p.update(3, "  Applied Math  ",
                "  about me  ",
                "  https://github.com/x  ",
                "   ",
                "  @ivan  ");

        assertThat(p.getCourse()).isEqualTo(3);
        assertThat(p.getDirection()).isEqualTo("Applied Math");
        assertThat(p.getAbout()).isEqualTo("about me");
        assertThat(p.getGithubUrl()).isEqualTo("https://github.com/x");
        assertThat(p.getPortfolioUrl()).isNull();   // было "   "
        assertThat(p.getContact()).isEqualTo("@ivan");
    }

    // --- update с недопустимым курсом ---
    @Test
    void update_rejectsInvalidCourse() {
        User u = user(UserRole.STUDENT);
        StudentProfile p = StudentProfile.create(u, 1, "CS");

        assertThatThrownBy(() -> p.update(7, "CS", null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- about длиннее 2000 ---
    @Test
    void update_rejectsTooLongAbout() {
        User u = user(UserRole.STUDENT);
        StudentProfile p = StudentProfile.create(u, 1, "CS");
        String longAbout = "a".repeat(2001);

        assertThatThrownBy(() -> p.update(1, "CS", longAbout, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}