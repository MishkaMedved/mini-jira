package ru.mishka_medved.jira.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.mishka_medved.jira.entity.Task;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {
    Page<Task> findAllByProjectId(Long projectId, Pageable pageable);

    Page<Task> findAllByParentId(Long parentId, Pageable pageable);
}
