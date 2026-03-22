package ru.mishka_medved.jira.vaadin;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

/** Утилиты для работы с Spring Security в Vaadin-контексте. */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static Optional<String> getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return Optional.empty();
        Object principal = auth.getPrincipal();
        if (principal instanceof UserDetails ud) return Optional.of(ud.getUsername());
        return Optional.of(principal.toString());
    }

    public static boolean isAuthenticated() {
        return getCurrentUsername().isPresent();
    }
}
