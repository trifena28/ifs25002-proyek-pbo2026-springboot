package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.FileStorage;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.AuthSession;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.RouteGuard;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.UserUseCase;

@Route(value = "profile", layout = MainLayout.class)
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;

    private final Div heroAvatar = new Div();
    private final Span heroName = new Span();
    private final Div heroRoleBox = new Div();
    private final Div roleBox = new Div();
    private final Span usernameValue = new Span();
    private final TextField fullName = new TextField("Nama lengkap");
    private final PasswordField newPassword = new PasswordField("Password baru (opsional)");
    private final Upload upload = new Upload();
    private final Span photoName = new Span("Belum ada foto");
    private final Image photo = new Image();
    private String photoPath;
    private User currentUser;

    public ProfileView(UserUseCase userUseCase, FileStorage fileStorage) {
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;

        addClassName("dashboard-page");
        setPadding(false);
        setSpacing(false);

        add(buildHero());
        add(buildContent());
    }

    private Div buildHero() {
        Div hero = new Div();
        hero.addClassName("profile-hero");

        heroAvatar.addClassName("profile-hero-avatar");
        hero.add(heroAvatar);

        Div copy = new Div();
        copy.addClassName("profile-hero-copy");
        Span eyebrow = new Span("PROFIL SAYA");
        eyebrow.addClassName("hero-eyebrow");
        heroName.addClassName("profile-hero-name");
        Div meta = new Div();
        meta.addClassName("profile-hero-meta");
        heroRoleBox.addClassName("profile-role-box");
        meta.add(heroRoleBox);
        Span status = new Span("Akun aktif");
        status.addClassName("online-pill");
        meta.add(status);
        copy.add(eyebrow, heroName, meta);

        hero.add(copy);
        return hero;
    }

    private Div buildContent() {
        Div grid = new Div();
        grid.addClassName("profile-grid");

        Div accountCard = new Div();
        accountCard.addClassName("section-card");
        accountCard.add(UiKit.sectionHeading("Informasi Akun",
                "Data ini tampil di dashboard dan riwayat pergerakan."));

        Div usernameRow = infoRow(VaadinIcon.USER, "Username", usernameValue);
        Div roleRow = infoRow(VaadinIcon.SHIELD, "Role", roleBox);
        accountCard.add(usernameRow, roleRow);

        fullName.setWidthFull();
        fullName.addClassName("profile-field");
        fullName.setPrefixComponent(UiKit.icon(VaadinIcon.USER, "field-icon"));
        accountCard.add(fullName);

        photo.setAlt("Foto profil");
        photo.addClassName("profile-photo");
        photo.setVisible(false);

        upload.setUploadHandler(UploadHandler.inMemory((metadata, data) -> {
            try {
                photoPath = fileStorage.store(data, metadata.fileName());
                photoName.setText(metadata.fileName());
                photo.setSrc(ViewSupport.imageUrl(photoPath));
                photo.setVisible(true);
                refreshAvatarPreview();
            } catch (DomainException exception) {
                ViewSupport.error(exception.getMessage());
            }
        }));
        upload.setAcceptedFileExtensions(".jpg", ".jpeg", ".png", ".webp");
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setMaxFiles(1);
        upload.setDropLabel(new Span("Tarik foto ke sini atau klik untuk memilih"));
        upload.addClassName("profile-upload");

        Div photoColumn = new Div();
        photoColumn.addClassName("profile-photo-column");
        Span photoLabel = new Span("Foto profil");
        photoLabel.addClassName("profile-field-label");
        photoName.addClassName("profile-photo-name");
        photoColumn.add(photoLabel, upload, photoName);

        HorizontalLayout photoRow = new HorizontalLayout(photo, photoColumn);
        photoRow.addClassName("profile-photo-row");
        photoRow.setWidthFull();
        accountCard.add(photoRow);

        Div securityCard = new Div();
        securityCard.addClassName("section-card");
        securityCard.add(UiKit.sectionHeading("Keamanan Akun",
                "Ganti password kapan pun tanpa kehilangan data."));

        newPassword.setWidthFull();
        newPassword.addClassName("profile-field");
        newPassword.setPrefixComponent(UiKit.icon(VaadinIcon.LOCK, "field-icon"));
        newPassword.setHelperText("Kosongkan bila tidak ingin mengganti password. Minimal 8 karakter.");
        securityCard.add(newPassword);

        Div tip = new Div(UiKit.icon(VaadinIcon.INFO_CIRCLE, "hint-icon"));
        tip.addClassName("profile-tip");
        tip.add(new Span("Password baru akan di-hash dengan BCrypt sebelum disimpan."));
        securityCard.add(tip);

        Button save = new Button("Simpan Perubahan", UiKit.icon(VaadinIcon.CHECK, "button-icon"),
                event -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClassName("profile-save");
        save.setWidthFull();
        securityCard.add(save);

        Span note = new Span("Nama, foto, dan password disimpan bersamaan.");
        note.addClassName("profile-save-note");
        securityCard.add(note);

        grid.add(accountCard, securityCard);
        return grid;
    }

    private Div infoRow(VaadinIcon symbol, String label, com.vaadin.flow.component.Component value) {
        Div row = new Div();
        row.addClassName("profile-info-row");
        Div iconWrap = new Div(UiKit.icon(symbol, "info-icon"));
        iconWrap.addClassName("profile-info-icon");
        Div copy = new Div();
        copy.addClassName("profile-info-copy");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("profile-info-label");
        value.getElement().getClassList().add("profile-info-value");
        copy.add(labelSpan, value);
        row.add(iconWrap, copy);
        return row;
    }

    private void save() {
        User current = AuthSession.currentUser().orElse(null);
        try {
            User updated = userUseCase.updateProfile(current, fullName.getValue(), newPassword.getValue(), photoPath);
            AuthSession.login(updated);
            ViewSupport.success("Profil berhasil diperbarui");
            refreshFields(updated);
        } catch (DomainException exception) {
            ViewSupport.error(exception.getMessage());
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteGuard.requireLogin(event)) {
            return;
        }
        AuthSession.currentUser().ifPresent(this::refreshFields);
    }

    private void refreshFields(User user) {
        currentUser = user;
        heroName.setText(user.fullName());
        usernameValue.setText(user.username());
        heroRoleBox.removeAll();
        heroRoleBox.add(UiKit.badge(user.role().name(), user.isAdmin() ? "admin" : "info"));
        roleBox.removeAll();
        roleBox.add(UiKit.badge(user.role().name(), user.isAdmin() ? "admin" : "info"));
        fullName.setValue(user.fullName());
        newPassword.clear();
        photoPath = user.photoPath();
        refreshAvatarPreview();
        if (user.photoPath() == null) {
            photo.setVisible(false);
            photoName.setText("Belum ada foto");
        } else {
            photo.setSrc(ViewSupport.imageUrl(user.photoPath()));
            photo.setVisible(true);
            photoName.setText("Foto tersimpan");
        }
    }

    private void refreshAvatarPreview() {
        heroAvatar.removeAll();
        String name = currentUser == null ? "Pengguna" : currentUser.fullName();
        heroAvatar.add(UiKit.avatar(name, photoPath, "avatar-xl"));
    }
}