package ru.mishka_medved.jira.vaadin.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import ru.mishka_medved.jira.dto.project.ProjectRequest;
import ru.mishka_medved.jira.dto.project.ProjectResponse;
import ru.mishka_medved.jira.vaadin.VaadinSessionStore;
import ru.mishka_medved.jira.vaadin.layout.MainLayout;

import com.vaadin.flow.router.RouteParameters;
import java.util.List;
import java.util.Map;

@Slf4j
@Route(value = "", layout = MainLayout.class)
@PageTitle("Проекты — Mini Jira")
@AnonymousAllowed
public class DashboardView extends VerticalLayout implements BeforeEnterObserver {

    private static final String API_PROJECTS = "/api/projects";

    private final RestClient restClient;
    private final Grid<ProjectResponse> grid = new Grid<>(ProjectResponse.class, false);

    public DashboardView(RestClient.Builder builder) {
        this.restClient = builder.baseUrl("http://localhost:8080").build();

        setSizeFull();
        setPadding(true);

        // ── Заголовок + кнопка создания ──────────────────────────────────────
        H3 title = new H3("Мои проекты");
        Button createBtn = new Button("+ Новый проект", VaadinIcon.PLUS.create(), e -> openCreateDialog());
        createBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout header = new HorizontalLayout(title, createBtn);
        header.setWidthFull();
        header.setJustifyContentMode(JustifyContentMode.BETWEEN);
        header.setDefaultVerticalComponentAlignment(Alignment.CENTER);

        // ── Таблица проектов ──────────────────────────────────────────────────
        grid.addColumn(ProjectResponse::name).setHeader("Название").setAutoWidth(true).setSortable(true);
        grid.addColumn(ProjectResponse::ownerUsername).setHeader("Владелец").setAutoWidth(true);
        grid.addColumn(p -> p.createdAt() != null ? p.createdAt().toLocalDate().toString() : "")
                .setHeader("Создан").setAutoWidth(true);
        grid.addComponentColumn(p -> {
            Button open = new Button("Открыть", VaadinIcon.FOLDER_OPEN.create(),
                    e -> getUI().ifPresent(ui -> ui.navigate(ProjectView.class,
                            new RouteParameters("projectId", String.valueOf(p.id())))));
            open.addThemeVariants(ButtonVariant.LUMO_SMALL);
            return open;
        }).setHeader("").setAutoWidth(true);

        grid.setSizeFull();

        add(header, grid);
        setFlexGrow(1, grid);
    }

    // ── Загрузка данных ───────────────────────────────────────────────────────

    private void loadProjects() {
        try {
            var page = restClient.get().uri(API_PROJECTS + "?size=100")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});

            if (page != null && page.containsKey("content")) {
                // Spring Page возвращает content как List
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> content = (List<Map<String, Object>>) page.get("content");
                List<ProjectResponse> projects = content.stream()
                        .map(m -> new ProjectResponse(
                                ((Number) m.get("id")).longValue(),
                                (String) m.get("name"),
                                (String) m.get("description"),
                                (String) m.get("ownerUsername"),
                                null))
                        .toList();
                grid.setItems(projects);
            }
        } catch (Exception ex) {
            log.error("Load projects error", ex);
            showError("Не удалось загрузить проекты");
        }
    }

    // ── Диалог создания проекта ───────────────────────────────────────────────

    private void openCreateDialog() {
        Dialog dialog = new Dialog("Новый проект");
        dialog.setWidth("400px");

        TextField nameField = new TextField("Название");
        nameField.setWidthFull();
        nameField.setRequired(true);

        TextArea descField = new TextArea("Описание");
        descField.setWidthFull();

        Button saveBtn = new Button("Создать", e -> {
            if (nameField.isEmpty()) {
                showError("Введите название проекта");
                return;
            }
            try {
                restClient.post().uri(API_PROJECTS)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                        .body(new ProjectRequest(nameField.getValue(), descField.getValue()))
                        .retrieve().toBodilessEntity();
                dialog.close();
                loadProjects();
                Notification.show("Проект создан!", 2000, Notification.Position.BOTTOM_END)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (Exception ex) {
                log.error("Create project error", ex);
                showError("Ошибка создания проекта");
            }
        });
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelBtn = new Button("Отмена", e -> dialog.close());

        FormLayout form = new FormLayout(nameField, descField);
        HorizontalLayout buttons = new HorizontalLayout(saveBtn, cancelBtn);
        dialog.add(form, buttons);
        dialog.open();
    }

    private void showError(String msg) {
        Notification n = Notification.show(msg, 3000, Notification.Position.TOP_CENTER);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!VaadinSessionStore.isLoggedIn()) {
            event.forwardTo(LoginView.class);
            return;
        }
        loadProjects();
    }
}
