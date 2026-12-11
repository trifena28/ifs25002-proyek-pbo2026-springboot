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

@Route("register")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {

    private final TextField username = new TextField("Username");
    private final TextField fullName = new TextField("Nama lengkap");
    private final PasswordField password = new PasswordField("Password");
    private final Button submit = new Button("Buat Akun");
    private final ProgressBar progress = new ProgressBar();

    public RegisterView(AuthPresenter presenter) {
        addClassName("auth-root");
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        Div hero = AuthScaffold.hero("PBO 2026 • DELCOM",
                "Mulai perjalanan P3K Anda.",
                "Buat akun untuk mencatat stok, memantau pergerakan, dan berkolaborasi menjaga kesehatan asrama.",
                "Pencatatan stok masuk dan keluar",
                "Ringkasan inventaris yang mudah dibaca",
                "Akses aman dengan password terenkripsi");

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
        username.setPlaceholder("Pilih username unik");
        username.setId("register-username");

        fullName.setWidthFull();
        fullName.addClassName("auth-field");
        fullName.setPrefixComponent(UiKit.icon(VaadinIcon.USER, "field-icon"));
        fullName.setPlaceholder("Nama lengkap Anda");
        fullName.setId("register-fullname");

        password.setWidthFull();
        password.addClassName("auth-field");
        password.setPrefixComponent(UiKit.icon(VaadinIcon.LOCK, "field-icon"));
        password.setPlaceholder("Minimal 8 karakter");
        password.setId("register-password");
        password.setHelperText("Gunakan minimal 8 karakter agar akun lebih aman.");

        submit.setWidthFull();
        submit.addClassName("auth-submit");
        submit.setId("register-submit");
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submit.setIcon(UiKit.icon(VaadinIcon.ARROW_RIGHT, "button-icon"));
        submit.setIconAfterText(true);

        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();
        progress.addClassName("auth-progress");

        submit.addClickListener(event -> {
            progress.setVisible(true);
            submit.setEnabled(false);
            AuthResult result = presenter.register(username.getValue(), fullName.getValue(), password.getValue());
            progress.setVisible(false);
            submit.setEnabled(true);
            if (result.success()) {
                ViewSupport.success(result.message());
                UI.getCurrent().navigate(LoginView.class);
            } else {
                ViewSupport.error(result.message());
            }
        });

        Anchor login = new Anchor("login", "Sudah punya akun? Masuk di sini");
        login.addClassName("auth-link");

        Div hint = new Div(UiKit.icon(VaadinIcon.SHIELD, "hint-icon"));
        hint.addClassName("auth-hint");
        hint.add(new Span("Password disimpan dalam bentuk hash BCrypt, bukan teks biasa."));

        card.add(cardBrand,
                AuthScaffold.heading("AKUN BARU", "Daftar akun SIP3K",
                        "Isi data di bawah ini. Proses hanya membutuhkan beberapa detik."),
                username, fullName, password, progress, submit, hint, login);
        side.add(card);
        add(AuthScaffold.shell(hero, side));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.isLoggedIn()) {
            event.forwardTo(DashboardView.class);
        }
    }
}
