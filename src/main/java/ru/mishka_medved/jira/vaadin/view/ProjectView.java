package ru.mishka_medved.jira.vaadin.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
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
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import ru.mishka_medved.jira.dto.task.TaskRequest;
import ru.mishka_medved.jira.dto.task.TaskResponse;
import ru.mishka_medved.jira.enums.Priority;
import ru.mishka_medved.jira.enums.TaskStatus;
import ru.mishka_medved.jira.vaadin.VaadinSessionStore;
import ru.mishka_medved.jira.vaadin.layout.MainLayout;

import com.vaadin.flow.router.RouteParameters;
import java.util.List;
import java.util.Map;

@Slf4j
@Route(value = "projects/:projectId", layout = MainLayout.class)
@PageTitle("Задачи проекта — Mini Jira")
@AnonymousAllowed
public class ProjectView extends VerticalLayout implements BeforeEnterObserver {

    private static final String PARAM_PROJECT_ID = "projectId";

    private final RestClient restClient;
    private final Grid<TaskResponse> grid = new Grid<>(TaskResponse.class, false);

    private Long projectId;
    private String projectName = "Проект";

    public ProjectView(RestClient.Builder builder) {
        this.restClient = builder.baseUrl("http://localhost:8080").build();
        setSizeFull();
        setPadding(true);
    }

    private void buildUi() {
        removeAll();

        // ── Заголовок ─────────────────────────────────────────────────────────
        Button backBtn = new Button(VaadinIcon.ARROW_LEFT.create(),
                e -> getUI().ifPresent(ui -> ui.navigate(DashboardView.class)));
        backBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        H3 title = new H3(projectName);

        Button createBtn = new Button("+ Задача", VaadinIcon.PLUS.create(),
                e -> openCreateTaskDialog());
        createBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout header = new HorizontalLayout(backBtn, title, createBtn);
        header.setWidthFull();
        header.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        header.expand(title);

        // ── Фильтр по статусу ─────────────────────────────────────────────────
        ComboBox<TaskStatus> statusFilter = new ComboBox<>("Статус");
        statusFilter.setItems(TaskStatus.values());
        statusFilter.setClearButtonVisible(true);
        statusFilter.addValueChangeListener(e -> loadTasks(e.getValue(), null));

        ComboBox<Priority> priorityFilter = new ComboBox<>("Приоритет");
        priorityFilter.setItems(Priority.values());
        priorityFilter.setClearButtonVisible(true);
        priorityFilter.addValueChangeListener(e -> loadTasks(statusFilter.getValue(), e.getValue()));

        TextField searchField = new TextField();
        searchField.setPlaceholder("Поиск по названию...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.addValueChangeListener(e -> loadTasksBySearch(e.getValue()));

        HorizontalLayout filters = new HorizontalLayout(statusFilter, priorityFilter, searchField);
        filters.setDefaultVerticalComponentAlignment(Alignment.END);

        // ── Таблица задач ─────────────────────────────────────────────────────
        grid.addColumn(TaskResponse::id).setHeader("#").setWidth("60px").setFlexGrow(0);
        grid.addColumn(TaskResponse::title).setHeader("Название").setAutoWidth(true).setSortable(true);
        grid.addComponentColumn(t -> statusBadge(t.status())).setHeader("Статус").setAutoWidth(true);
        grid.addComponentColumn(t -> priorityBadge(t.priority())).setHeader("Приоритет").setAutoWidth(true);
        grid.addColumn(t -> t.assigneeUsername() != null ? t.assigneeUsername() : "—")
                .setHeader("Исполнитель").setAutoWidth(true);
        grid.addColumn(t -> t.subtaskCount() > 0 ? "📎 " + t.subtaskCount() : "")
                .setHeader("Подзадачи").setAutoWidth(true);
        grid.addComponentColumn(t -> {
            Button open = new Button("Открыть", e ->
                    getUI().ifPresent(ui -> ui.navigate(TaskDetailView.class,
                            new RouteParameters("taskId", String.valueOf(t.id())))));
            open.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            return open;
        }).setAutoWidth(true);

        grid.setSizeFull();

        add(header, filters, grid);
        setFlexGrow(1, grid);
        loadTasks(null, null);
    }

    // ── Загрузка задач ────────────────────────────────────────────────────────

    private void loadTasks(TaskStatus status, Priority priority) {
        try {
            StringBuilder uri = new StringBuilder("/api/projects/" + projectId + "/tasks?size=100");
            if (status   != null) uri.append("&status=").append(status);
            if (priority != null) uri.append("&priority=").append(priority);

            fetchAndSetTasks(uri.toString());
        } catch (Exception ex) {
            log.error("Load tasks error", ex);
            showError("Не удалось загрузить задачи");
        }
    }

    private void loadTasksBySearch(String search) {
        try {
            String uri = "/api/projects/" + projectId + "/tasks?size=100"
                    + (search != null && !search.isBlank() ? "&search=" + search : "");
            fetchAndSetTasks(uri);
        } catch (Exception ex) {
            log.error("Search tasks error", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private void fetchAndSetTasks(String uri) {
        var page = restClient.get().uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                .retrieve()
                .body(Map.class);

        if (page != null && page.containsKey("content")) {
            List<Map<String, Object>> content = (List<Map<String, Object>>) page.get("content");
            List<TaskResponse> tasks = content.stream().map(this::mapToTaskResponse).toList();
            grid.setItems(tasks);
        }
    }

    // ── Диалог создания задачи ────────────────────────────────────────────────

    private void openCreateTaskDialog() {
        Dialog dialog = new Dialog("Новая задача");
        dialog.setWidth("450px");

        TextField titleField = new TextField("Название");
        titleField.setWidthFull();
        titleField.setRequired(true);

        TextArea descField = new TextArea("Описание");
        descField.setWidthFull();

        ComboBox<Priority> priorityBox = new ComboBox<>("Приоритет");
        priorityBox.setItems(Priority.values());
        priorityBox.setValue(Priority.MEDIUM);
        priorityBox.setWidthFull();

        Button saveBtn = new Button("Создать", e -> {
            if (titleField.isEmpty()) { showError("Введите название"); return; }
            try {
                restClient.post().uri("/api/projects/" + projectId + "/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                        .body(new TaskRequest(titleField.getValue(), descField.getValue(),
                                priorityBox.getValue(), null, null))
                        .retrieve().toBodilessEntity();
                dialog.close();
                loadTasks(null, null);
                Notification.show("Задача создана!", 2000, Notification.Position.BOTTOM_END)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (Exception ex) {
                log.error("Create task error", ex);
                showError("Ошибка создания задачи");
            }
        });
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        FormLayout form = new FormLayout(titleField, descField, priorityBox);
        HorizontalLayout buttons = new HorizontalLayout(saveBtn,
                new Button("Отмена", ev -> dialog.close()));
        dialog.add(form, buttons);
        dialog.open();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Span statusBadge(TaskStatus status) {
        Span badge = new Span(status.name());
        String color = switch (status) {
            case TODO        -> "var(--lumo-contrast-40pct)";
            case IN_PROGRESS -> "var(--lumo-primary-color)";
            case IN_REVIEW   -> "var(--lumo-warning-color)";
            case DONE        -> "var(--lumo-success-color)";
        };
        badge.getStyle()
                .set("color", color)
                .set("font-weight", "600")
                .set("font-size", "var(--lumo-font-size-s)");
        return badge;
    }

    private Span priorityBadge(Priority priority) {
        Span badge = new Span(priority.name());
        String color = switch (priority) {
            case LOW      -> "var(--lumo-success-color)";
            case MEDIUM   -> "var(--lumo-primary-color)";
            case HIGH     -> "var(--lumo-warning-color)";
            case CRITICAL -> "var(--lumo-error-color)";
        };
        badge.getStyle().set("color", color).set("font-weight", "600")
                .set("font-size", "var(--lumo-font-size-s)");
        return badge;
    }

    @SuppressWarnings("unchecked")
    private TaskResponse mapToTaskResponse(Map<String, Object> m) {
        return new TaskResponse(
                m.get("id") != null ? ((Number) m.get("id")).longValue() : null,
                (String) m.get("title"),
                (String) m.get("description"),
                m.get("status") != null ? TaskStatus.valueOf((String) m.get("status")) : null,
                m.get("priority") != null ? Priority.valueOf((String) m.get("priority")) : null,
                m.get("projectId") != null ? ((Number) m.get("projectId")).longValue() : null,
                (String) m.get("projectName"),
                m.get("assigneeId") != null ? ((Number) m.get("assigneeId")).longValue() : null,
                (String) m.get("assigneeUsername"),
                m.get("reporterId") != null ? ((Number) m.get("reporterId")).longValue() : null,
                (String) m.get("reporterUsername"),
                m.get("parentId") != null ? ((Number) m.get("parentId")).longValue() : null,
                m.get("subtaskCount") != null ? ((Number) m.get("subtaskCount")).intValue() : 0,
                m.get("commentCount") != null ? ((Number) m.get("commentCount")).intValue() : 0,
                null, null
        );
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
        String id = event.getRouteParameters().get(PARAM_PROJECT_ID).orElse(null);
        if (id == null) { event.forwardTo(DashboardView.class); return; }
        projectId = Long.parseLong(id);
        buildUi();
    }
}
