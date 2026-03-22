package ru.mishka_medved.jira.service;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mishka_medved.jira.dto.task.*;
import ru.mishka_medved.jira.entity.JiraUser;
import ru.mishka_medved.jira.entity.Project;
import ru.mishka_medved.jira.entity.Task;
import ru.mishka_medved.jira.exception.ResourceNotFoundException;
import ru.mishka_medved.jira.repository.ProjectRepository;
import ru.mishka_medved.jira.repository.TaskRepository;
import ru.mishka_medved.jira.repository.UserRepository;
import ru.mishka_medved.jira.kafka.TaskEvent;
import ru.mishka_medved.jira.kafka.TaskEvent.EventType;
import ru.mishka_medved.jira.kafka.TaskEventProducer;
import ru.mishka_medved.jira.specification.TaskSpecification;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TaskService {

    private static final String CACHE_TASKS = "tasks";

    private final TaskRepository    taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository    userRepository;
    private final TaskEventProducer eventProducer;

    // ── Создание задачи / подзадачи ───────────────────────────────────────────

    @Transactional
    public TaskResponse create(Long projectId, TaskRequest request, String reporterUsername) {
        Project project = findProject(projectId);
        JiraUser reporter = findUser(reporterUsername);
        JiraUser assignee = request.assigneeId() != null ? findUserById(request.assigneeId()) : null;
        Task parent = request.parentId() != null ? findTask(request.parentId()) : null;

        Task task = Task.builder()
                .title(request.title())
                .description(request.description())
                .priority(request.priority())
                .project(project)
                .reporter(reporter)
                .assignee(assignee)
                .parent(parent)
                .build();

        TaskResponse response = toResponse(taskRepository.save(task));
        eventProducer.send(new TaskEvent(
                EventType.TASK_CREATED, task.getId(), task.getTitle(),
                task.getProject().getId(),
                assignee != null ? assignee.getUsername() : null,
                reporter.getUsername(), null, LocalDateTime.now()
        ));
        return response;
    }

    // ── Получение ─────────────────────────────────────────────────────────────

    @Cacheable(value = CACHE_TASKS, key = "#id")
    public TaskResponse getById(Long id) {
        return toResponse(findTask(id));
    }

    /**
     * Задачи проекта с фильтрацией и поиском.
     */
    public Page<TaskResponse> getByProject(Long projectId, TaskFilterRequest filter, Pageable pageable) {
        Specification<Task> spec = TaskSpecification.byProject(projectId)
                .and(TaskSpecification.byFilter(filter));
        return taskRepository.findAll(spec, pageable).map(this::toResponse);
    }

    /**
     * Подзадачи конкретной задачи.
     */
    public Page<TaskResponse> getSubtasks(Long parentId, Pageable pageable) {
        return taskRepository.findAllByParentId(parentId, pageable).map(this::toResponse);
    }

    // ── Обновление ────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = CACHE_TASKS, key = "#id")
    public TaskResponse update(Long id, TaskRequest request) {
        Task task = findTask(id);
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        if (request.assigneeId() != null) {
            task.setAssignee(findUserById(request.assigneeId()));
        }
        return toResponse(taskRepository.save(task));
    }

    @Transactional
    @CacheEvict(value = CACHE_TASKS, key = "#id")
    public TaskResponse changeStatus(Long id, TaskStatusRequest request) {
        Task task = findTask(id);
        task.setStatus(request.status());
        TaskResponse response = toResponse(taskRepository.save(task));
        eventProducer.send(new TaskEvent(
                EventType.STATUS_CHANGED, task.getId(), task.getTitle(),
                task.getProject().getId(),
                task.getAssignee() != null ? task.getAssignee().getUsername() : null,
                task.getReporter().getUsername(), request.status(), LocalDateTime.now()
        ));
        return response;
    }

    @Transactional
    @CacheEvict(value = CACHE_TASKS, key = "#id")
    public TaskResponse changeAssignee(Long id, TaskAssigneeRequest request) {
        Task task = findTask(id);
        JiraUser assignee = request.assigneeId() != null ? findUserById(request.assigneeId()) : null;
        task.setAssignee(assignee);
        TaskResponse response = toResponse(taskRepository.save(task));
        if (assignee != null) {
            eventProducer.send(new TaskEvent(
                    EventType.TASK_ASSIGNED, task.getId(), task.getTitle(),
                    task.getProject().getId(), assignee.getUsername(),
                    task.getReporter().getUsername(), null, LocalDateTime.now()
            ));
        }
        return response;
    }

    // ── Удаление ──────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = CACHE_TASKS, key = "#id")
    public void delete(Long id) {
        taskRepository.delete(findTask(id));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }

    private JiraUser findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    private JiraUser findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    TaskResponse toResponse(Task t) {
        return new TaskResponse(
                t.getId(),
                t.getTitle(),
                t.getDescription(),
                t.getStatus(),
                t.getPriority(),
                t.getProject().getId(),
                t.getProject().getName(),
                t.getAssignee() != null ? t.getAssignee().getId() : null,
                t.getAssignee() != null ? t.getAssignee().getUsername() : null,
                t.getReporter().getId(),
                t.getReporter().getUsername(),
                t.getParent() != null ? t.getParent().getId() : null,
                t.getSubtasks().size(),
                t.getComments().size(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }
}
