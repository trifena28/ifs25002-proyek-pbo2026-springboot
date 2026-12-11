package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.RouteGuard;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.UserUseCase;

import java.util.List;
import java.util.Locale;

@Route(value = "users", layout = MainLayout.class)
public class UsersView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final Grid<User> grid = new Grid<>(User.class, false);
    private final TextField search = new TextField();
    private final Span total = new Span("0");
    private final Span admins = new Span("0");
    private List<User> users = List.of();

    public UsersView(UserUseCase userUseCase) {
        this.userUseCase = userUseCase;
        addClassName("dashboard-page");
        setPadding(false);
        setSpacing(false);

        add(UiKit.pageHeader("ADMINISTRATOR", "Daftar User",
                "Pantau seluruh akun yang terdaftar dan lihat pergerakan stok mereka.",
                statPill(VaadinIcon.USERS, "Total user", total),
                statPill(VaadinIcon.SHIELD, "Admin", admins)));

        Div card = new Div();
        card.addClassName("section-card");
        card.addClassName("table-card");

        Div head = new Div();
        head.addClassName("section-card-head");
        head.add(UiKit.sectionHeading("Semua Akun",
                "Gunakan pencarian untuk menemukan user dengan cepat."));

        search.setPlaceholder("Cari nama atau username...");
        search.setClearButtonVisible(true);
        search.setPrefixComponent(UiKit.icon(VaadinIcon.SEARCH, "field-icon"));
        search.addClassName("toolbar-search");
        search.setWidth("280px");
        search.addValueChangeListener(event -> applyFilter());
        head.add(search);
        card.add(head);

        grid.addClassName("users-grid");
        grid.addComponentColumn(this::userCell).setHeader("User").setWidth("280px").setFlexGrow(1);
        grid.addComponentColumn(this::roleCell).setHeader("Role").setWidth("130px");
        grid.addComponentColumn(this::actionCell).setHeader("Aksi").setWidth("210px");
        grid.setHeight("460px");
        card.add(grid);

        add(card);
    }

    private Div statPill(VaadinIcon symbol, String label, Span value) {
        Div pill = new Div();
        pill.addClassName("header-stat");
        Div iconWrap = new Div(UiKit.icon(symbol, "header-stat-icon"));
        iconWrap.addClassName("header-stat-icon-wrap");
        Div copy = new Div();
        copy.addClassName("header-stat-copy");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("header-stat-label");
        value.addClassName("header-stat-value");
        copy.add(labelSpan, value);
        pill.add(iconWrap, copy);
        return pill;
    }

    private Div userCell(User user) {
        Div cell = new Div();
        cell.addClassName("user-cell");
        cell.add(UiKit.avatar(user.fullName(), user.photoPath(), "avatar-md"));
        Div copy = new Div();
        copy.addClassName("user-cell-copy");
        Span name = new Span(user.fullName());
        name.addClassName("user-cell-name");
        Span username = new Span("@" + user.username());
        username.addClassName("user-cell-username");
        copy.add(name, username);
        cell.add(copy);
        return cell;
    }

    private Span roleCell(User user) {
        return UiKit.badge(user.role().name(), user.isAdmin() ? "admin" : "info");
    }

    private Div actionCell(User user) {
        Div cell = new Div();
        cell.addClassName("row-actions");
        Button movements = new Button("Pergerakan", UiKit.icon(VaadinIcon.CHART, "button-icon"),
                event -> UI.getCurrent().navigate("user-movements?userId=" + user.id()));
        movements.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        cell.add(movements);
        return cell;
    }

    private void applyFilter() {
        String keyword = search.getValue() == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        List<User> filtered = users.stream()
                .filter(user -> keyword.isEmpty()
                        || user.username().toLowerCase(Locale.ROOT).contains(keyword)
                        || user.fullName().toLowerCase(Locale.ROOT).contains(keyword))
                .toList();
        grid.setItems(filtered);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteGuard.requireAdmin(event)) {
            return;
        }
        users = userUseCase.listUsers();
        total.setText(String.valueOf(users.size()));
        admins.setText(String.valueOf(users.stream().filter(User::isAdmin).count()));
        applyFilter();
    }
}
