package ru.mishka_medved.jira.vaadin.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import ru.mishka_medved.jira.dto.comment.CommentRequest;
import ru.mishka_medved.jira.dto.comment.CommentResponse;
import ru.mishka_medved.jira.dto.task.TaskStatusRequest;
import ru.mishka_medved.jira.enums.TaskStatus;
import ru.mishka_medved.jira.vaadin.VaadinSessionStore;
import ru.mishka_medved.jira.vaadin.layout.MainLayout;

import com.vaadin.flow.router.RouteParameters;
import java.util.List;
import java.util.Map;

@Slf4j
@Route(value = "tasks/:taskId", layout = MainLayout.class)
@PageTitle("Задача — Mini Jira")
@AnonymousAllowed
public class TaskDetailView extends VerticalLayout implements BeforeEnterObserver {

    private static final String PARAM_TASK_ID = "taskId";

    private final RestClient restClient;
    private Long taskId;

    // Секции UI
    private final H2          titleLabel      = new H2();
    private final Paragraph   descLabel       = new Paragraph();
    private final Span        statusBadge     = new Span();
    private final Span        priorityBadge   = new Span();
    private final Span        assigneeLabel   = new Span();
    private final Span        reporterLabel   = new Span();
    private final VerticalLayout subtasksList = new VerticalLayout();
    private final VerticalLayout commentsList = new VerticalLayout();
    private final ComboBox<TaskStatus> statusBox = new ComboBox<>("Изменить статус");
    private final TextArea    commentInput    = new TextArea("Новый комментарий");

    public TaskDetailView(RestClient.Builder builder) {
        this.restClient = builder.baseUrl("http://localhost:8080").build();
        setSizeFull();
        setPadding(true);
        setMaxWidth("900px");
        getStyle().set("margin", "0 auto");
    }

    private void buildUi(Map<String, Object> task) {
        removeAll();

        // ── Навигация назад ───────────────────────────────────────────────────
        Long projectId = task.get("projectId") != null
                ? ((Number) task.get("projectId")).longValue() : null;
        Button backBtn = new Button(VaadinIcon.ARROW_LEFT.create(), e ->
                getUI().ifPresent(ui -> {
                    if (projectId != null)
                        ui.navigate(ProjectView.class, new RouteParameters("projectId", String.valueOf(projectId)));
                    else
                        ui.navigate(DashboardView.class);
                }));
        backBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        // ── Заголовок ─────────────────────────────────────────────────────────
        titleLabel.setText((String) task.get("title"));
        descLabel.setText(task.get("description") != null ? (String) task.get("description") : "");

        styleStatusBadge((String) task.get("status"));
        stylePriorityBadge((String) task.get("priority"));

        assigneeLabel.setText("👤 Исполнитель: " +
                (task.get("assigneeUsername") != null ? task.get("assigneeUsername") : "не назначен"));
        reporterLabel.setText("✍ Автор: " + task.get("reporterUsername"));

        // ── Смена статуса ─────────────────────────────────────────────────────
        statusBox.setItems(TaskStatus.values());
        statusBox.setValue(TaskStatus.valueOf((String) task.get("status")));
        statusBox.setWidth("200px");
        Button applyStatus = new Button("Применить", e -> changeStatus());
        applyStatus.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        HorizontalLayout statusRow = new HorizontalLayout(statusBox, applyStatus);
        statusRow.setDefaultVerticalComponentAlignment(Alignment.END);

        // ── Мета-информация ───────────────────────────────────────────────────
        HorizontalLayout badges = new HorizontalLayout(statusBadge, priorityBadge);
        badges.setSpacing(true);

        VerticalLayout meta = new VerticalLayout(badges, assigneeLabel, reporterLabel, statusRow);
        meta.setPadding(false);
        meta.setSpacing(false);
        meta.getStyle().set("background", "var(--lumo-contrast-5pct)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("padding", "var(--lumo-space-m)");

        // ── Подзадачи ─────────────────────────────────────────────────────────
        H4 subtasksTitle = new H4("Подзадачи");
        subtasksList.setPadding(false);
        subtasksList.setSpacing(false);
        loadSubtasks();

        // ── Комментарии ───────────────────────────────────────────────────────
        H4 commentsTitle = new H4("Комментарии");
        commentsList.setPadding(false);
        commentsList.setSpacing(true);
        loadComments();

        commentInput.setWidthFull();
        commentInput.setMinHeight("80px");
        Button sendComment = new Button("Отправить", VaadinIcon.PAPERPLANE.create(),
                e -> sendComment());
        sendComment.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        add(
                backBtn,
                titleLabel,
                descLabel,
                meta,
                new Hr(),
                subtasksTitle, subtasksList,
                new Hr(),
                commentsTitle, commentsList,
                commentInput, sendComment
        );
    }

    // ── Смена статуса ─────────────────────────────────────────────────────────

    private void changeStatus() {
        try {
            restClient.patch().uri("/api/tasks/" + taskId + "/status")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                    .body(new TaskStatusRequest(statusBox.getValue()))
                    .retrieve().toBodilessEntity();
            styleStatusBadge(statusBox.getValue().name());
            Notification.show("Статус обновлён", 2000, Notification.Position.BOTTOM_END)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (Exception ex) {
            log.error("Change status error", ex);
            showError("Ошибка смены статуса");
        }
    }

    // ── Подзадачи ─────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private void loadSubtasks() {
        subtasksList.removeAll();
        try {
            var page = restClient.get().uri("/api/tasks/" + taskId + "/subtasks?size=50")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                    .retrieve().body(Map.class);

            if (page != null && page.containsKey("content")) {
                List<Map<String, Object>> items = (List<Map<String, Object>>) page.get("content");
                if (items.isEmpty()) {
                    subtasksList.add(new Span("Подзадач нет"));
                } else {
                    items.forEach(s -> {
                        Long sid = ((Number) s.get("id")).longValue();
                        Button link = new Button("↳ " + s.get("title"),
                                e -> getUI().ifPresent(ui -> ui.navigate(TaskDetailView.class,
                                        new RouteParameters(PARAM_TASK_ID, String.valueOf(sid)))));
                        link.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                        subtasksList.add(link);
                    });
                }
            }
        } catch (Exception ex) {
            log.error("Load subtasks error", ex);
        }
    }

    // ── Комментарии ───────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private void loadComments() {
        commentsList.removeAll();
        try {
            var page = restClient.get().uri("/api/tasks/" + taskId + "/comments?size=50&sort=createdAt,asc")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                    .retrieve().body(Map.class);

            if (page != null && page.containsKey("content")) {
                List<Map<String, Object>> items = (List<Map<String, Object>>) page.get("content");
                if (items.isEmpty()) {
                    commentsList.add(new Span("Комментариев пока нет"));
                } else {
                    items.forEach(c -> commentsList.add(buildCommentCard(c)));
                }
            }
        } catch (Exception ex) {
            log.error("Load comments error", ex);
        }
    }

    private VerticalLayout buildCommentCard(Map<String, Object> c) {
        Span author = new Span("👤 " + c.get("authorUsername"));
        author.getStyle().set("font-weight", "600").set("font-size", "var(--lumo-font-size-s)");
        Paragraph text = new Paragraph((String) c.get("text"));
        text.getStyle().set("margin", "4px 0 0 0");

        VerticalLayout card = new VerticalLayout(author, text);
        card.setPadding(true);
        card.setSpacing(false);
        card.getStyle()
                .set("background", "var(--lumo-contrast-5pct)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("margin-bottom", "var(--lumo-space-s)");
        return card;
    }

    private void sendComment() {
        if (commentInput.isEmpty()) return;
        try {
            restClient.post().uri("/api/tasks/" + taskId + "/comments")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                    .body(new CommentRequest(commentInput.getValue()))
                    .retrieve().toBodilessEntity();
            commentInput.clear();
            loadComments();
        } catch (Exception ex) {
            log.error("Send comment error", ex);
            showError("Ошибка отправки комментария");
        }
    }

    // ── Стилизация бейджей ────────────────────────────────────────────────────

    private void styleStatusBadge(String status) {
        statusBadge.setText("● " + status);
        String color = switch (status) {
            case "TODO"        -> "var(--lumo-contrast-60pct)";
            case "IN_PROGRESS" -> "var(--lumo-primary-color)";
            case "IN_REVIEW"   -> "var(--lumo-warning-color)";
            case "DONE"        -> "var(--lumo-success-color)";
            default            -> "var(--lumo-contrast-60pct)";
        };
        statusBadge.getStyle().set("color", color).set("font-weight", "700");
    }

    private void stylePriorityBadge(String priority) {
        priorityBadge.setText("▲ " + priority);
        String color = switch (priority) {
            case "LOW"      -> "var(--lumo-success-color)";
            case "MEDIUM"   -> "var(--lumo-primary-color)";
            case "HIGH"     -> "var(--lumo-warning-color)";
            case "CRITICAL" -> "var(--lumo-error-color)";
            default         -> "var(--lumo-contrast-60pct)";
        };
        priorityBadge.getStyle().set("color", color).set("font-weight", "700");
    }

    private void showError(String msg) {
        Notification n = Notification.show(msg, 3000, Notification.Position.TOP_CENTER);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void beforeEnter(BeforeEnterEvent event) {
        if (!VaadinSessionStore.isLoggedIn()) {
            event.forwardTo(LoginView.class);
            return;
        }
        String id = event.getRouteParameters().get(PARAM_TASK_ID).orElse(null);
        if (id == null) { event.forwardTo(DashboardView.class); return; }
        taskId = Long.parseLong(id);
        try {
            Map<String, Object> task = restClient.get().uri("/api/tasks/" + taskId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + VaadinSessionStore.getToken())
                    .retrieve().body(Map.class);
            if (task != null) buildUi(task);
        } catch (Exception ex) {
            log.error("Load task error", ex);
            event.forwardTo(DashboardView.class);
        }
    }
}
