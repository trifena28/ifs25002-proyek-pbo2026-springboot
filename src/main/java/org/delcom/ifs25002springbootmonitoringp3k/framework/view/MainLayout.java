package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.HighlightConditions;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.AuthSession;

import java.util.Optional;

/**
 * Kerangka utama aplikasi: sidebar gelap dengan navigasi berikon, topbar,
 * dan kartu pengguna di bagian bawah.
 */
public class MainLayout extends AppLayout {

    public MainLayout() {
        addClassName("app-shell");
        setPrimarySection(Section.DRAWER);

        addToNavbar(buildTopbar());
        addToDrawer(buildDrawer());
    }

    private HorizontalLayout buildTopbar() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.addClassName("drawer-toggle");

        Div brand = new Div();
        brand.addClassName("topbar-brand");
        Span brandName = new Span("SIP3K");
        brandName.addClassName("topbar-brand-name");
        Span brandDivider = new Span("•");
        brandDivider.addClassName("topbar-divider");
        Span brandCaption = new Span("Monitoring Stok Obat P3K");
        brandCaption.addClassName("topbar-brand-caption");
        brand.add(brandName, brandDivider, brandCaption);

        Div spacer = new Div();
        spacer.addClassName("topbar-spacer");

        Span date = new Span(UiKit.formatToday());
        date.addClassName("topbar-date");

        Span ai = new Span(UiKit.icon(VaadinIcon.MAGIC, "chip-icon"), new Span("AI Copilot aktif"));
        ai.addClassName("topbar-ai");

        Optional<User> current = AuthSession.currentUser();
        HorizontalLayout userArea = new HorizontalLayout();
        userArea.addClassName("topbar-user");
        userArea.setAlignItems(FlexComponent.Alignment.CENTER);
        current.ifPresent(user -> {
            userArea.add(UiKit.avatar(user.fullName(), user.photoPath(), "avatar-sm"));
            Div identity = new Div();
            identity.addClassName("topbar-identity");
            Span name = new Span(user.fullName());
            name.addClassName("topbar-user-name");
            Span role = new Span(user.role().name());
            role.addClassName("topbar-user-role");
            identity.add(name, role);
            userArea.add(identity);
        });

        HorizontalLayout topbar = new HorizontalLayout(toggle, brand, spacer, date, ai, userArea);
        topbar.addClassName("topbar");
        topbar.setWidthFull();
        topbar.setAlignItems(FlexComponent.Alignment.CENTER);
        return topbar;
    }

    private VerticalLayout buildDrawer() {
        VerticalLayout drawer = new VerticalLayout();
        drawer.addClassName("app-drawer");
        drawer.setPadding(false);
        drawer.setSpacing(false);

        Div brand = new Div();
        brand.addClassName("drawer-brand");
        Image logo = new Image("/icons/logo.svg", "Logo SIP3K");
        logo.addClassName("drawer-logo");
        Div brandText = new Div();
        brandText.addClassName("drawer-brand-text");
        Span brandName = new Span("SIP3K");
        brandName.addClassName("drawer-brand-name");
        Span brandCaption = new Span("Smart P3K Inventory");
        brandCaption.addClassName("drawer-brand-caption");
        brandText.add(brandName, brandCaption);
        brand.add(logo, brandText);

        Span menuLabel = new Span("MENU UTAMA");
        menuLabel.addClassName("drawer-section-label");

        drawer.add(brand, menuLabel);
        drawer.add(navLink("Dashboard", VaadinIcon.DASHBOARD, DashboardView.class));
        drawer.add(navLink("AI Cek Gejala", VaadinIcon.STETHOSCOPE, SymptomCheckerView.class));
        drawer.add(navLink("Profil Saya", VaadinIcon.USER, ProfileView.class));

        Optional<User> current = AuthSession.currentUser();
        if (current.isPresent() && current.get().isAdmin()) {
            Span adminLabel = new Span("ADMINISTRATOR");
            adminLabel.addClassName("drawer-section-label");
            drawer.add(adminLabel);
            drawer.add(navLink("Daftar User", VaadinIcon.USERS, UsersView.class));
            drawer.add(navLink("Pergerakan User", VaadinIcon.CHART, UserMovementsView.class));
        }

        Div spacer = new Div();
        spacer.addClassName("drawer-spacer");
        drawer.add(spacer);

        Div userCard = new Div();
        userCard.addClassName("drawer-user-card");
        current.ifPresent(user -> {
            userCard.add(UiKit.avatar(user.fullName(), user.photoPath(), "avatar-md"));
            Div identity = new Div();
            identity.addClassName("drawer-user-identity");
            Span name = new Span(user.fullName());
            name.addClassName("drawer-user-name");
            Span role = UiKit.badge(user.role().name(), user.isAdmin() ? "admin" : "info");
            identity.add(name, role);
            userCard.add(identity);
        });
        if (current.isEmpty()) {
            userCard.add(new Span("Belum masuk"));
        }
        drawer.add(userCard);

        Button logout = new Button("Keluar", UiKit.icon(VaadinIcon.SIGN_OUT, "logout-icon"), event -> {
            AuthSession.logout();
            UI.getCurrent().getPage().setLocation("/login");
        });
        logout.addClassName("logout-button");
        logout.setWidthFull();
        drawer.add(logout);

        return drawer;
    }

    private RouterLink navLink(String label, VaadinIcon symbol, Class<? extends Component> target) {
        RouterLink link = new RouterLink();
        link.setRoute(target);
        link.add(UiKit.icon(symbol, "nav-icon"), new Span(label));
        link.addClassName("nav-link");
        link.setHighlightCondition(HighlightConditions.sameLocation());
        return link;
    }
}
