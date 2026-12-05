package ru.alyospective.user.event;

import java.time.Instant;
import java.util.UUID;
import ru.alyospective.common.event.DomainEvent;

public record SessionRevocationRequested(UUID eventId, Instant occurredAt, UUID userId)
        implements DomainEvent {}
