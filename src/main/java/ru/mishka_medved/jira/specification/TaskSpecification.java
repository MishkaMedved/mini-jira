package ru.mishka_medved.jira.specification;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import ru.mishka_medved.jira.dto.task.TaskFilterRequest;
import ru.mishka_medved.jira.entity.Task;
import ru.mishka_medved.jira.enums.Priority;
import ru.mishka_medved.jira.enums.TaskStatus;

import java.util.ArrayList;
import java.util.List;

public final class TaskSpecification {

    private TaskSpecification() {}

    public static Specification<Task> byProject(Long projectId) {
        return (root, query, cb) -> cb.equal(root.get("project").get("id"), projectId);
    }

    public static Specification<Task> byFilter(TaskFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.search() != null && !filter.search().isBlank()) {
                String pattern = "%" + filter.search().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")),       pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.priority() != null) {
                predicates.add(cb.equal(root.get("priority"), filter.priority()));
            }
            if (filter.assigneeId() != null) {
                predicates.add(cb.equal(root.get("assignee").get("id"), filter.assigneeId()));
            }
            if (filter.reporterId() != null) {
                predicates.add(cb.equal(root.get("reporter").get("id"), filter.reporterId()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
