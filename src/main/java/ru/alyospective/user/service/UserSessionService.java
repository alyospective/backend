package ru.alyospective.user.service;

import jakarta.servlet.http.HttpSession;
import java.util.Objects;
import java.util.UUID;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserSessionService {

    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    public UserSessionService(FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.sessions = sessions;
    }

    @Transactional
    public void revokeAllSessions(UUID userId) {
        Objects.requireNonNull(userId, "userId");
        sessions.findByPrincipalName(userId.toString()).keySet().forEach(sessions::deleteById);
    }

    @Transactional
    public void revokeOtherSessions(UUID userId, HttpSession currentSession) {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(currentSession, "currentSession");
        String currentId = currentSession.getId();
        sessions.findByPrincipalName(userId.toString()).keySet().stream()
                .filter(id -> !id.equals(currentId))
                .forEach(sessions::deleteById);
    }
}
