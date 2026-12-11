package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Potongan UI kecil yang dipakai ulang agar tampilan seluruh halaman konsisten.
 */
final class UiKit {

    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", INDONESIAN);
    private static final DateTimeFormatter SHORT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", INDONESIAN);

    private UiKit() {
    }

    static Icon icon(VaadinIcon symbol, String className) {
        Icon icon = symbol.create();
        icon.addClassName("ui-icon");
        if (className != null && !className.isBlank()) {
            icon.addClassName(className);
        }
        return icon;
    }

    static Span badge(String text, String tone) {
        Span badge = new Span(text);
        badge.addClassName("badge");
        badge.addClassName("badge-" + tone);
        return badge;
    }

    static Div avatar(String fullName, String photoPath) {
        return avatar(fullName, photoPath, "avatar-md");
    }

    static Div avatar(String fullName, String photoPath, String sizeClass) {
        Div avatar = new Div();
        avatar.addClassName("avatar");
        avatar.addClassName(sizeClass);
        if (photoPath != null && !photoPath.isBlank()) {
            Image image = new Image(ViewSupport.imageUrl(photoPath), fullName == null ? "Foto" : fullName);
            image.addClassName("avatar-image");
            avatar.add(image);
        } else {
            Span initials = new Span(initials(fullName));
            initials.addClassName("avatar-initials");
            avatar.add(initials);
        }
        return avatar;
    }

    static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase(Locale.ROOT);
    }

    static Div sectionHeading(String title, String subtitle) {
        Div wrapper = new Div();
        wrapper.addClassName("section-heading");
        Span titleSpan = new Span(title);
        titleSpan.addClassName("section-title");
        Span subtitleSpan = new Span(subtitle);
        subtitleSpan.addClassName("section-subtitle");
        wrapper.add(titleSpan, subtitleSpan);
        return wrapper;
    }

    static Div pageHeader(String eyebrow, String title, String subtitle, Component... actions) {
        Div header = new Div();
        header.addClassName("page-header");
        Div copy = new Div();
        copy.addClassName("page-header-copy");
        Span eyebrowSpan = new Span(eyebrow);
        eyebrowSpan.addClassName("page-eyebrow");
        Span titleSpan = new Span(title);
        titleSpan.addClassName("page-title");
        Span subtitleSpan = new Span(subtitle);
        subtitleSpan.addClassName("page-subtitle");
        copy.add(eyebrowSpan, titleSpan, subtitleSpan);
        Div actionRow = new Div(actions);
        actionRow.addClassName("page-header-actions");
        header.add(copy, actionRow);
        return header;
    }

    static Div infoTile(VaadinIcon symbol, String label, String value, String tone) {
        Div tile = new Div();
        tile.addClassName("info-tile");
        tile.addClassName("tone-" + tone);
        Div iconWrap = new Div(icon(symbol, "tile-icon"));
        iconWrap.addClassName("tile-icon-wrap");
        Div text = new Div();
        text.addClassName("tile-text");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("tile-label");
        Span valueSpan = new Span(value);
        valueSpan.addClassName("tile-value");
        text.add(labelSpan, valueSpan);
        tile.add(iconWrap, text);
        return tile;
    }

    static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(SHORT_DATE_FORMAT);
    }

    static String formatToday() {
        return LocalDate.now().format(DATE_FORMAT);
    }

    static String firstName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Sahabat P3K";
        }
        return fullName.trim().split("\\s+")[0];
    }
}
