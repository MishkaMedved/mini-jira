package ru.mishka_medved.jira.dto.comment;

import jakarta.validation.constraints.NotBlank;

public record CommentRequest(
        @NotBlank(message = "Comment text is required")
        String text
) {}
