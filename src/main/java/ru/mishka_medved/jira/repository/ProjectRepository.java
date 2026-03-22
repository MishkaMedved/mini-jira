package ru.mishka_medved.jira.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mishka_medved.jira.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    Page<Project> findAllByOwnerId(Long ownerId, Pageable pageable);
}
