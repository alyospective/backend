package ru.alyospective.user.service;

import java.util.Objects;
import java.util.UUID;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;

@Service
public class UserSessionService {
    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    public UserSessionService(FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.sessions = sessions;
    }

    public void revokeAllSessions(UUID userId) {
        Objects.requireNonNull(userId, "userId");
        sessions.findByPrincipalName(userId.toString()).keySet().forEach(sessions::deleteById);
    }

    public void revokeOtherSessions(UUID userId, String currentSessionId) {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(currentSessionId, "currentSessionId");
        sessions.findByPrincipalName(userId.toString()).keySet().stream()
                .filter(id -> !id.equals(currentSessionId))
                .forEach(sessions::deleteById);
    }
}
