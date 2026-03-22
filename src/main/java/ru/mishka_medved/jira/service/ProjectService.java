package ru.mishka_medved.jira.service;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mishka_medved.jira.dto.project.ProjectRequest;
import ru.mishka_medved.jira.dto.project.ProjectResponse;
import ru.mishka_medved.jira.entity.JiraUser;
import ru.mishka_medved.jira.entity.Project;
import ru.mishka_medved.jira.exception.ResourceNotFoundException;
import ru.mishka_medved.jira.repository.ProjectRepository;
import ru.mishka_medved.jira.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private static final String CACHE_PROJECTS = "projects";

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    // ── Создание ──────────────────────────────────────────────────────────────

    @Transactional
    public ProjectResponse create(ProjectRequest request, String username) {
        JiraUser owner = findUser(username);
        Project project = Project.builder()
                .name(request.name())
                .description(request.description())
                .owner(owner)
                .build();
        return toResponse(projectRepository.save(project));
    }

    // ── Получение ─────────────────────────────────────────────────────────────

    @Cacheable(value = CACHE_PROJECTS, key = "#id")
    public ProjectResponse getById(Long id) {
        return toResponse(findProject(id));
    }

    public Page<ProjectResponse> getAll(Pageable pageable) {
        return projectRepository.findAll(pageable).map(this::toResponse);
    }

    // ── Обновление ────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = CACHE_PROJECTS, key = "#id")
    public ProjectResponse update(Long id, ProjectRequest request, String username) {
        Project project = findProject(id);
        checkOwner(project, username);
        project.setName(request.name());
        project.setDescription(request.description());
        return toResponse(projectRepository.save(project));
    }

    // ── Удаление ──────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = CACHE_PROJECTS, key = "#id")
    public void delete(Long id, String username) {
        Project project = findProject(id);
        checkOwner(project, username);
        projectRepository.delete(project);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }

    private JiraUser findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    private void checkOwner(Project project, String username) {
        if (!project.getOwner().getUsername().equals(username)) {
            throw new AccessDeniedException("Only project owner can modify it");
        }
    }

    private ProjectResponse toResponse(Project p) {
        return new ProjectResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getOwner().getUsername(),
                p.getCreatedAt()
        );
    }
}
