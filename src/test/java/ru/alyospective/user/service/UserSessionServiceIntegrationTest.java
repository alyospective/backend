package ru.alyospective.user.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.alyospective.common.security.UserRole;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class UserSessionServiceIntegrationTest {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired UserSessionService service;

    @Autowired FindByIndexNameSessionRepository<? extends Session> repository;

    @Test
    void savesSessionWithUserIdAsPrincipalName() {
        UUID userId = UUID.randomUUID();
        String sessionId = createSession(repository, userId);
        assertThat(repository.findByPrincipalName(userId.toString())).containsOnlyKeys(sessionId);
    }

    @Test
    void revokesAllSessionsOfOneUserOnly() {
        UUID userId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        String first = createSession(repository, userId);
        String second = createSession(repository, userId);
        String foreign = createSession(repository, otherUserId);
        service.revokeAllSessions(userId);
        assertThat(repository.findById(first)).isNull();
        assertThat(repository.findById(second)).isNull();
        assertThat(repository.findById(foreign)).isNotNull();
    }

    @Test
    void keepsCurrentSession() {
        UUID userId = UUID.randomUUID();
        String current = createSession(repository, userId);
        String other = createSession(repository, userId);
        service.revokeOtherSessions(userId, current);
        assertThat(repository.findById(current)).isNotNull();
        assertThat(repository.findById(other)).isNull();
    }

    private static <S extends Session> String createSession(
            SessionRepository<S> repo, UUID userId) {
        var principal = new UserPrincipal(userId, "hash", UserRole.STUDENT, true);
        var authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities());
        S session = repo.createSession();
        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(authentication));
        repo.save(session);
        return session.getId();
    }
}
