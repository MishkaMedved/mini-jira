package ru.mishka_medved.jira.dto.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectRequest(

        @NotBlank(message = "Project name is required")
        @Size(max = 100, message = "Name must be up to 100 characters")
        String name,

        String description
) {}
