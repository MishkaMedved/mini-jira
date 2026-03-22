package ru.mishka_medved.jira.dto.task;

public record TaskAssigneeRequest(
        // null — снять исполнителя
        Long assigneeId
) {}
