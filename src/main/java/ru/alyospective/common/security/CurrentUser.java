package ru.alyospective.common.security;

import java.util.UUID;

public record CurrentUser(UUID iserId, UserRole role) {}
