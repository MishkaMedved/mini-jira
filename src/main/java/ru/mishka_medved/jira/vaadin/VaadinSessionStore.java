package ru.mishka_medved.jira.vaadin;

import com.vaadin.flow.server.VaadinSession;

/**
 * Хранит JWT-токен и имя пользователя в сессии Vaadin.
 * Используется Views для авторизованных REST-вызовов.
 */
public final class VaadinSessionStore {

    private static final String KEY_TOKEN    = "jwt_token";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ROLE     = "role";

    private VaadinSessionStore() {}

    public static void save(String token, String username, String role) {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(KEY_TOKEN,    token);
        session.setAttribute(KEY_USERNAME, username);
        session.setAttribute(KEY_ROLE,     role);
    }

    public static String getToken() {
        return (String) VaadinSession.getCurrent().getAttribute(KEY_TOKEN);
    }

    public static String getUsername() {
        return (String) VaadinSession.getCurrent().getAttribute(KEY_USERNAME);
    }

    public static String getRole() {
        return (String) VaadinSession.getCurrent().getAttribute(KEY_ROLE);
    }

    public static boolean isLoggedIn() {
        return getToken() != null;
    }

    public static void clear() {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(KEY_TOKEN,    null);
        session.setAttribute(KEY_USERNAME, null);
        session.setAttribute(KEY_ROLE,     null);
    }
}
