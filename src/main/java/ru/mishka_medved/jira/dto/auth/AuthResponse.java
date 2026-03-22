package ru.mishka_medved.jira.dto.auth;

public record AuthResponse(
        String token,
        String username,
        String role
) {}
