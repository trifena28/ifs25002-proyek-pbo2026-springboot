package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter.AuthPresenter;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter.AuthResult;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.AuthSession;

@Route("login")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthPresenter presenter;
    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password");
    private final Button submit = new Button("Masuk ke Dashboard");
    private final ProgressBar progress = new ProgressBar();

    public LoginView(AuthPresenter presenter) {
        this.presenter = presenter;
        addClassName("auth-root");
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        Div hero = AuthScaffold.hero("PBO 2026 • DELCOM",
                "Kelola P3K dengan tenang.",
                "Satu dashboard untuk stok obat, pergerakan, dan rekomendasi pengadaan berbasis AI.",
                "Pantau stok kritis secara real-time",
                "AI menyusun prioritas pengadaan otomatis",
                "Riwayat pergerakan lengkap dan aman");

        VerticalLayout side = AuthScaffold.formSide();
        VerticalLayout card = AuthScaffold.card();

        Div cardBrand = new Div();
        cardBrand.addClassName("auth-card-brand");
        Image logo = new Image("/icons/logo.svg", "Logo SIP3K");
        logo.addClassName("auth-card-logo");
        Span brandName = new Span("SIP3K");
        brandName.addClassName("auth-card-brand-name");
        cardBrand.add(logo, brandName);

        username.setWidthFull();
        username.addClassName("auth-field");
        username.setPrefixComponent(UiKit.icon(VaadinIcon.USER, "field-icon"));
        username.setPlaceholder("Masukkan username");

        password.setWidthFull();
        password.addClassName("auth-field");
        password.setPrefixComponent(UiKit.icon(VaadinIcon.LOCK, "field-icon"));
        password.setPlaceholder("Masukkan password");

        submit.setWidthFull();
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submit.addClassName("auth-submit");
        submit.setIcon(UiKit.icon(VaadinIcon.ARROW_RIGHT, "button-icon"));
        submit.setIconAfterText(true);

        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();
        progress.addClassName("auth-progress");

        ViewSupport.setNativeInputId(username, "login-username");
        ViewSupport.setNativeInputId(password, "login-password");
        submit.setId("login-submit");
        submit.addClickListener(event -> login());

        Anchor register = new Anchor("register", "Belum punya akun? Daftar sekarang");
        register.addClassName("auth-link");

        Div demo = AuthScaffold.demoBox("admin", "admin", () -> {
            username.setValue("admin");
            password.setValue("admin");
            username.focus();
        });

        Div divider = new Div(new Span("atau"));
        divider.addClassName("auth-divider");

        card.add(cardBrand,
                AuthScaffold.heading("SELAMAT DATANG", "Masuk ke akun Anda",
                        "Gunakan kredensial yang sudah terdaftar untuk melanjutkan."),
                username, password, progress, submit, divider, register, demo);
        side.add(card);
        add(AuthScaffold.shell(hero, side));
    }

    private void login() {
        progress.setVisible(true);
        submit.setEnabled(false);
        AuthResult result = presenter.login(username.getValue(), password.getValue());
        progress.setVisible(false);
        submit.setEnabled(true);
        if (result.success()) {
            AuthSession.login(result.user());
            UI.getCurrent().navigate(DashboardView.class);
        } else {
            ViewSupport.error(result.message());
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.isLoggedIn()) {
            event.forwardTo(DashboardView.class);
        }
    }
}
