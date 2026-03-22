package ru.mishka_medved.jira.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mishka_medved.jira.entity.JiraUser;

import java.util.Optional;

public interface UserRepository extends JpaRepository<JiraUser, Long> {
    Optional<JiraUser> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
