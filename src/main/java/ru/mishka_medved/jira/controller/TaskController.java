package ru.mishka_medved.jira.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import ru.mishka_medved.jira.dto.task.*;
import ru.mishka_medved.jira.service.TaskService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "Управление задачами")
public class TaskController {

    private final TaskService taskService;

    // ── Создание ──────────────────────────────────────────────────────────────

    @PostMapping("/projects/{projectId}/tasks")
    @Operation(summary = "Создать задачу в проекте (parentId в теле = подзадача)")
    public ResponseEntity<TaskResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.create(projectId, request, user.getUsername()));
    }

    // ── Получение ─────────────────────────────────────────────────────────────

    @GetMapping("/tasks/{id}")
    @Operation(summary = "Получить задачу по ID")
    public ResponseEntity<TaskResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(taskService.getById(id));
    }

    @GetMapping("/projects/{projectId}/tasks")
    @Operation(summary = "Задачи проекта с фильтрацией и поиском")
    public ResponseEntity<Page<TaskResponse>> getByProject(
            @PathVariable Long projectId,
            TaskFilterRequest filter,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ResponseEntity.ok(taskService.getByProject(projectId, filter, pageable));
    }

    @GetMapping("/tasks/{id}/subtasks")
    @Operation(summary = "Подзадачи задачи")
    public ResponseEntity<Page<TaskResponse>> getSubtasks(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(taskService.getSubtasks(id, pageable));
    }

    // ── Обновление ────────────────────────────────────────────────────────────

    @PutMapping("/tasks/{id}")
    @Operation(summary = "Обновить задачу")
    public ResponseEntity<TaskResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequest request
    ) {
        return ResponseEntity.ok(taskService.update(id, request));
    }

    @PatchMapping("/tasks/{id}/status")
    @Operation(summary = "Изменить статус задачи")
    public ResponseEntity<TaskResponse> changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody TaskStatusRequest request
    ) {
        return ResponseEntity.ok(taskService.changeStatus(id, request));
    }

    @PatchMapping("/tasks/{id}/assignee")
    @Operation(summary = "Назначить / снять исполнителя")
    public ResponseEntity<TaskResponse> changeAssignee(
            @PathVariable Long id,
            @RequestBody TaskAssigneeRequest request
    ) {
        return ResponseEntity.ok(taskService.changeAssignee(id, request));
    }

    // ── Удаление ──────────────────────────────────────────────────────────────

    @DeleteMapping("/tasks/{id}")
    @Operation(summary = "Удалить задачу")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        taskService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
