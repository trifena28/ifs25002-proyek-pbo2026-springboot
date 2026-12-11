package org.delcom.ifs25002springbootmonitoringp3k.framework.auth;

import com.vaadin.flow.router.BeforeEnterEvent;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.framework.view.DashboardView;
import org.delcom.ifs25002springbootmonitoringp3k.framework.view.LoginView;

import java.util.Optional;

/**
 * Proteksi rute sederhana: halaman privat wajib login, halaman admin wajib role ADMIN.
 */
public final class RouteGuard {

    private RouteGuard() {
    }

    public static boolean requireLogin(BeforeEnterEvent event) {
        if (AuthSession.currentUser().isEmpty()) {
            event.forwardTo(LoginView.class);
            return false;
        }
        return true;
    }

    public static boolean requireAdmin(BeforeEnterEvent event) {
        if (!requireLogin(event)) {
            return false;
        }
        Optional<User> user = AuthSession.currentUser();
        if (user.isPresent() && !user.get().isAdmin()) {
            event.forwardTo(DashboardView.class);
            return false;
        }
        return true;
    }
}
