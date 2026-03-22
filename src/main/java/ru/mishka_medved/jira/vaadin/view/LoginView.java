package ru.mishka_medved.jira.vaadin.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import ru.mishka_medved.jira.dto.auth.AuthResponse;
import ru.mishka_medved.jira.dto.auth.LoginRequest;
import ru.mishka_medved.jira.dto.auth.RegisterRequest;
import ru.mishka_medved.jira.vaadin.VaadinSessionStore;

@Slf4j
@Route("login")
@PageTitle("Вход — Mini Jira")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private static final String API_LOGIN    = "/api/auth/login";
    private static final String API_REGISTER = "/api/auth/register";

    private final RestClient restClient;

    private final TextField     usernameField = new TextField("Имя пользователя");
    private final PasswordField passwordField = new PasswordField("Пароль");
    private final TextField     emailField    = new TextField("Email (только для регистрации)");

    public LoginView(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.baseUrl("http://localhost:8080").build();

        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        H2 title = new H2("Mini Jira");

        final String FIELD_WIDTH = "300px";
        usernameField.setWidth(FIELD_WIDTH);
        passwordField.setWidth(FIELD_WIDTH);
        emailField.setWidth(FIELD_WIDTH);
        emailField.setVisible(false);

        Button loginBtn = new Button("Войти", e -> doLogin());
        loginBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginBtn.setWidth("300px");

        Button registerBtn = new Button("Зарегистрироваться", e -> doRegister());
        registerBtn.setWidth("300px");

        Paragraph switchLink = new Paragraph();
        // Объявляем массив чтобы обойти ограничение effectively-final в лямбде
        Button[] switchBtnRef = new Button[1];
        switchBtnRef[0] = new Button("Нет аккаунта? Регистрация", e -> {
            boolean reg = !emailField.isVisible();
            emailField.setVisible(reg);
            loginBtn.setVisible(!reg);
            registerBtn.setVisible(reg);
            switchBtnRef[0].setText(reg ? "Уже есть аккаунт? Войти" : "Нет аккаунта? Регистрация");
        });
        Button switchBtn = switchBtnRef[0];
        switchBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        registerBtn.setVisible(false);

        // VerticalLayout сохраняет заданную ширину полей без смещения влево
        VerticalLayout form = new VerticalLayout(usernameField, emailField, passwordField);
        form.setWidth("300px");
        form.setPadding(false);
        form.setSpacing(true);

        add(title, form, loginBtn, registerBtn, switchLink, switchBtn);
    }

    private void doLogin() {
        if (usernameField.isEmpty() || passwordField.isEmpty()) {
            showError("Заполните все поля");
            return;
        }
        try {
            AuthResponse resp = restClient.post().uri(API_LOGIN)
                    .body(new LoginRequest(usernameField.getValue(), passwordField.getValue()))
                    .retrieve()
                    .body(AuthResponse.class);
            if (resp != null) {
                VaadinSessionStore.save(resp.token(), resp.username(), resp.role());
                getUI().ifPresent(ui -> ui.navigate(DashboardView.class));
            }
        } catch (HttpClientErrorException ex) {
            showError(ex.getStatusCode() == HttpStatus.UNAUTHORIZED
                    ? "Неверный логин или пароль" : "Ошибка входа: " + ex.getMessage());
        } catch (Exception ex) {
            log.error("Login error", ex);
            showError("Сервер недоступен");
        }
    }

    private void doRegister() {
        if (usernameField.isEmpty() || emailField.isEmpty() || passwordField.isEmpty()) {
            showError("Заполните все поля");
            return;
        }
        try {
            AuthResponse resp = restClient.post().uri(API_REGISTER)
                    .body(new RegisterRequest(
                            usernameField.getValue(),
                            emailField.getValue(),
                            passwordField.getValue()))
                    .retrieve()
                    .body(AuthResponse.class);
            if (resp != null) {
                VaadinSessionStore.save(resp.token(), resp.username(), resp.role());
                getUI().ifPresent(ui -> ui.navigate(DashboardView.class));
            }
        } catch (HttpClientErrorException ex) {
            showError("Ошибка регистрации: " + ex.getResponseBodyAsString());
        } catch (Exception ex) {
            log.error("Register error", ex);
            showError("Сервер недоступен");
        }
    }

    private void showError(String msg) {
        Notification n = Notification.show(msg, 3000, Notification.Position.TOP_CENTER);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        // Уже залогинен — редирект на дашборд
        if (VaadinSessionStore.isLoggedIn()) {
            event.forwardTo(DashboardView.class);
        }
    }
}
