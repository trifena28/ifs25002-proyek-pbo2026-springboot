package org.delcom.ifs25002springbootmonitoringp3k.framework.auth;

import com.vaadin.flow.server.VaadinSession;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;

import java.util.Optional;

/**
 * Menyimpan identitas pengguna pada VaadinSession. Cookie sesi (JSESSIONID)
 * otomatis dipakai ulang sehingga login bertahan setelah refresh.
 */
public final class AuthSession {

    static final String USER_KEY = "auth.user";
    static final String LOGGED_OUT_KEY = "auth.logged.out";

    private AuthSession() {
    }

    public static void login(User user) {
        VaadinSession session = requireSession();
        session.setAttribute(USER_KEY, user);
        session.setAttribute(LOGGED_OUT_KEY, Boolean.FALSE);
    }

    public static boolean isLoggedIn() {
        return currentUser().isPresent();
    }

    public static Optional<User> currentUser() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return Optional.empty();
        }
        Object user = session.getAttribute(USER_KEY);
        if (user instanceof User current) {
            return Optional.of(current);
        }
        return Optional.empty();
    }

    public static User requireUser() {
        return currentUser().orElseThrow(() -> new IllegalStateException("Belum login"));
    }

    public static void logout() {
        VaadinSession session = requireSession();
        session.setAttribute(USER_KEY, null);
        session.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
    }

    private static VaadinSession requireSession() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            throw new IllegalStateException("Sesi Vaadin tidak tersedia");
        }
        return session;
    }
}
