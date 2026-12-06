package ru.alyospective.user.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import ru.alyospective.TestcontainersConfiguration;
import ru.alyospective.common.security.UserRole;
import ru.alyospective.user.model.User;
import ru.alyospective.user.model.UserStatus;

// Every test runs in a transaction that is rolled back at the end, so tests do not affect each
// other.
// In PostgreSQL a failed statement aborts the transaction, so each "rejected" test
// ends with exactly one failing statement.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class UserRepositoryIT {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC);

    @Autowired UserRepository users;

    @Autowired JdbcTemplate jdbc;

    private static User user(String email, UserRole role) {
        return User.register(UUID.randomUUID(), email, "hash", "Ivan Ivanov", role, CLOCK);
    }

    // ==========================================
    // DATABASE CONSTRAINTS
    // ==========================================

    @Test
    void duplicateEmailIsRejected() {
        users.saveAndFlush(user("a@example.com", UserRole.STUDENT));

        assertThatThrownBy(() -> users.saveAndFlush(user("a@example.com", UserRole.ADVISOR)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void notNormalizedEmailIsRejectedByDatabase() {
        // Raw SQL bypasses the domain, so only the CHECK constraint can stop this row.
        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "insert into users.users"
                                                + " (id, email, password_hash, full_name, role)"
                                                + " values (?, 'Ivan@Example.com', 'x', 'Ivan', 'STUDENT')",
                                        UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void studentProfileWithValidCourseIsAccepted() {
        // Control test: proves the negative tests below fail because of the course or role,
        // and not because of a typo in the SQL.
        User student = users.saveAndFlush(user("s@example.com", UserRole.STUDENT));

        int inserted =
                jdbc.update(
                        "insert into users.student_profiles (user_id, role, course, direction)"
                                + " values (?, 'STUDENT', 3, 'CS')",
                        student.getId());

        assertThat(inserted).isEqualTo(1);
    }

    @Test
    void courseOutsideRangeIsRejectedByDatabase() {
        User student = users.saveAndFlush(user("s@example.com", UserRole.STUDENT));

        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "insert into users.student_profiles"
                                                + " (user_id, role, course, direction)"
                                                + " values (?, 'STUDENT', 7, 'CS')",
                                        student.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void studentProfileForAdvisorIsRejectedByDatabase() {
        // The composite FK (user_id, role) does not find the pair (advisor id, 'STUDENT').
        User advisor = users.saveAndFlush(user("adv@example.com", UserRole.ADVISOR));

        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "insert into users.student_profiles"
                                                + " (user_id, role, course, direction)"
                                                + " values (?, 'STUDENT', 2, 'CS')",
                                        advisor.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingUserDeletesItsProfile() {
        User student = users.saveAndFlush(user("s@example.com", UserRole.STUDENT));
        jdbc.update(
                "insert into users.student_profiles (user_id, role, course, direction)"
                        + " values (?, 'STUDENT', 3, 'CS')",
                student.getId());

        jdbc.update("delete from users.users where id = ?", student.getId());

        Integer left =
                jdbc.queryForObject(
                        "select count(*) from users.student_profiles where user_id = ?",
                        Integer.class,
                        student.getId());
        assertThat(left).isZero();
    }

    // ==========================================
    // OPTIMISTIC LOCKING (@Version)
    // ==========================================

    @Test
    void versionGrowsOnUpdate() {
        User saved = users.saveAndFlush(user("v@example.com", UserRole.STUDENT));
        assertThat(saved.getVersion()).isZero();

        saved.rename("Petr Petrov");
        users.saveAndFlush(saved);

        assertThat(saved.getVersion()).isEqualTo(1L);
    }

    // ==========================================
    // QUERIES
    // ==========================================

    @Test
    void findsUserByNormalizedEmail() {
        users.saveAndFlush(user("  Find@Example.com ", UserRole.STUDENT));

        assertThat(users.findByEmail("find@example.com")).isPresent();
        assertThat(users.findByEmail("nobody@example.com")).isEmpty();
    }

    @Test
    void existsByEmailReportsExistingAndMissingUsers() {
        users.saveAndFlush(user("here@example.com", UserRole.STUDENT));

        assertThat(users.existsByEmail("here@example.com")).isTrue();
        assertThat(users.existsByEmail("missing@example.com")).isFalse();
    }

    @Test
    void searchFiltersByRoleAndStatusWithPagination() {
        users.deleteAllInBatch(); // rolled back with the test; makes the counts below exact

        users.saveAndFlush(user("student@example.com", UserRole.STUDENT));
        users.saveAndFlush(user("advisor@example.com", UserRole.ADVISOR));
        User blocked = user("blocked@example.com", UserRole.STUDENT);
        blocked.block();
        users.saveAndFlush(blocked);

        Page<User> firstPage = users.search(null, null, PageRequest.of(0, 2));
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getContent()).hasSize(2);

        Page<User> students = users.search(UserRole.STUDENT, null, PageRequest.of(0, 10));
        assertThat(students.getTotalElements()).isEqualTo(2);

        Page<User> blockedUsers = users.search(null, UserStatus.BLOCKED, PageRequest.of(0, 10));
        assertThat(blockedUsers.getContent())
                .extracting(User::getEmail)
                .containsExactly("blocked@example.com");

        Page<User> activeAdvisors =
                users.search(UserRole.ADVISOR, UserStatus.ACTIVE, PageRequest.of(0, 10));
        assertThat(activeAdvisors.getTotalElements()).isEqualTo(1);
    }
}
