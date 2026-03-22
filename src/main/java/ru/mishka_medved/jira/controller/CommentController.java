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
import ru.mishka_medved.jira.dto.comment.CommentRequest;
import ru.mishka_medved.jira.dto.comment.CommentResponse;
import ru.mishka_medved.jira.service.CommentService;

@RestController
@RequestMapping("/api/tasks/{taskId}/comments")
@RequiredArgsConstructor
@Tag(name = "Comments", description = "Комментарии к задачам")
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @Operation(summary = "Добавить комментарий к задаче")
    public ResponseEntity<CommentResponse> create(
            @PathVariable Long taskId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commentService.create(taskId, request, user.getUsername()));
    }

    @GetMapping
    @Operation(summary = "Комментарии задачи (с пагинацией)")
    public ResponseEntity<Page<CommentResponse>> getByTask(
            @PathVariable Long taskId,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ResponseEntity.ok(commentService.getByTask(taskId, pageable));
    }

    @DeleteMapping("/{commentId}")
    @Operation(summary = "Удалить комментарий (только автор)")
    public ResponseEntity<Void> delete(
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @AuthenticationPrincipal UserDetails user
    ) {
        commentService.delete(commentId, user.getUsername());
        return ResponseEntity.noContent().build();
    }
}
