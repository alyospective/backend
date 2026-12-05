package ru.alyospective.user.event;

import java.util.UUID;

public record SessionRevocationRequested(UUID userId) {}
