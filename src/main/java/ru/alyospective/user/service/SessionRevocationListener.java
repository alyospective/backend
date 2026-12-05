package ru.alyospective.user.service;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import ru.alyospective.user.event.SessionRevocationRequested;

@Component
public class SessionRevocationListener {

    private final UserSessionService sessions;

    public SessionRevocationListener(UserSessionService sessions) {
        this.sessions = sessions;
    }

    @ApplicationModuleListener
    public void on(SessionRevocationRequested event) {
        sessions.revokeAllSessions(event.userId());
    }
}
