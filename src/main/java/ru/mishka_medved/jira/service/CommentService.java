package ru.mishka_medved.jira.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mishka_medved.jira.dto.comment.CommentRequest;
import ru.mishka_medved.jira.dto.comment.CommentResponse;
import ru.mishka_medved.jira.entity.Comment;
import ru.mishka_medved.jira.entity.JiraUser;
import ru.mishka_medved.jira.entity.Task;
import ru.mishka_medved.jira.exception.ResourceNotFoundException;
import ru.mishka_medved.jira.kafka.TaskEvent;
import ru.mishka_medved.jira.kafka.TaskEvent.EventType;
import ru.mishka_medved.jira.kafka.TaskEventProducer;
import ru.mishka_medved.jira.repository.CommentRepository;
import ru.mishka_medved.jira.repository.TaskRepository;
import ru.mishka_medved.jira.repository.UserRepository;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository    taskRepository;
    private final UserRepository    userRepository;
    private final TaskEventProducer eventProducer;

    @Transactional
    public CommentResponse create(Long taskId, CommentRequest request, String authorUsername) {
        Task task = findTask(taskId);
        JiraUser author = findUser(authorUsername);
        Comment comment = Comment.builder()
                .text(request.text())
                .task(task)
                .author(author)
                .build();
        CommentResponse response = toResponse(commentRepository.save(comment));
        eventProducer.send(new TaskEvent(
                EventType.COMMENT_ADDED, task.getId(), task.getTitle(),
                task.getProject().getId(),
                task.getAssignee() != null ? task.getAssignee().getUsername() : null,
                author.getUsername(), null, LocalDateTime.now()
        ));
        return response;
    }

    public Page<CommentResponse> getByTask(Long taskId, Pageable pageable) {
        return commentRepository.findAllByTaskId(taskId, pageable).map(this::toResponse);
    }

    @Transactional
    public void delete(Long commentId, String username) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", commentId));
        if (!comment.getAuthor().getUsername().equals(username)) {
            throw new AccessDeniedException("Only comment author can delete it");
        }
        commentRepository.delete(comment);
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private JiraUser findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    private CommentResponse toResponse(Comment c) {
        return new CommentResponse(
                c.getId(),
                c.getText(),
                c.getAuthor().getId(),
                c.getAuthor().getUsername(),
                c.getTask().getId(),
                c.getCreatedAt()
        );
    }
}
