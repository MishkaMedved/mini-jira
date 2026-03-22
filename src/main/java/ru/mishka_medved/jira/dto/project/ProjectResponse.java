package ru.mishka_medved.jira.dto.project;

import java.time.LocalDateTime;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        String ownerUsername,
        LocalDateTime createdAt
) {}
