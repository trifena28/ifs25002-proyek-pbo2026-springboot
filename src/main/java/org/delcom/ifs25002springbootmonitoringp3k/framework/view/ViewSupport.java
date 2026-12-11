package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

final class ViewSupport {

    private ViewSupport() {
    }

    static void success(String message) {
        Notification notification = Notification.show(message, 3000, Notification.Position.TOP_END);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    static void error(String message) {
        Notification notification = Notification.show(message, 4500, Notification.Position.MIDDLE);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    /**
     * Menaruh id pada elemen host sekaligus input native di dalam shadow DOM,
     * agar mudah diuji oleh alat uji browser.
     */
    static void setNativeInputId(Component component, String id) {
        component.setId(id);
        component.getElement().executeJs("this.inputElement.id = $0", id);
    }

    static String imageUrl(String storedName) {
        return storedName == null ? null : "/uploads/" + storedName;
    }
}
