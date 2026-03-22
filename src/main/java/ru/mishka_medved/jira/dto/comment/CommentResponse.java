package ru.mishka_medved.jira.dto.comment;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        String text,
        Long authorId,
        String authorUsername,
        Long taskId,
        LocalDateTime createdAt
) {}
