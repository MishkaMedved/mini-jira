package ru.mishka_medved.jira.vaadin.layout;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.ParentLayout;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import ru.mishka_medved.jira.vaadin.VaadinSessionStore;
import ru.mishka_medved.jira.vaadin.view.DashboardView;
import ru.mishka_medved.jira.vaadin.view.LoginView;

// MainLayout используется как @ParentLayout в дочерних View через layout = MainLayout.class
@AnonymousAllowed
public class MainLayout extends AppLayout {

    public MainLayout() {
        createHeader();
        createDrawer();
    }

    private void createHeader() {
        H2 logo = new H2("Mini Jira");
        logo.getStyle().set("font-size", "var(--lumo-font-size-l)").set("margin", "0");

        Span userInfo = new Span(VaadinSessionStore.isLoggedIn()
                ? "  " + VaadinSessionStore.getUsername() : "");
        userInfo.getStyle().set("color", "var(--lumo-secondary-text-color)");

        Button logoutBtn = new Button("Выйти", VaadinIcon.SIGN_OUT.create(), e -> {
            VaadinSessionStore.clear();
            getUI().ifPresent(ui -> ui.navigate(LoginView.class));
        });
        logoutBtn.getStyle().set("margin-left", "auto");
        logoutBtn.setVisible(VaadinSessionStore.isLoggedIn());

        HorizontalLayout header = new HorizontalLayout(new DrawerToggle(), logo, userInfo, logoutBtn);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.setWidthFull();
        header.expand(userInfo);
        header.getStyle().set("padding", "0 var(--lumo-space-m)");

        addToNavbar(header);
    }

    private void createDrawer() {
        RouterLink dashboardLink = new RouterLink("Проекты", DashboardView.class);
        dashboardLink.getStyle()
                .set("display", "block")
                .set("padding", "var(--lumo-space-s) var(--lumo-space-m)")
                .set("color", "var(--lumo-body-text-color)")
                .set("text-decoration", "none")
                .set("font-weight", "500");

        VerticalLayout drawerContent = new VerticalLayout(dashboardLink);
        drawerContent.setSizeFull();
        drawerContent.setPadding(true);
        drawerContent.setSpacing(false);
        addToDrawer(drawerContent);
    }
}