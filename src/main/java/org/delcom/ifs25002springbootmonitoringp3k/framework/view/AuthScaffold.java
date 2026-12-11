package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Kerangka halaman autentikasi: panel brand berwarna di kiri dan kartu form di kanan.
 */
final class AuthScaffold {

    private AuthScaffold() {
    }

    static HorizontalLayout shell(Div hero, VerticalLayout formSide) {
        HorizontalLayout shell = new HorizontalLayout(hero, formSide);
        shell.addClassName("auth-shell");
        shell.setSizeFull();
        shell.setPadding(false);
        shell.setSpacing(false);
        return shell;
    }

    static Div hero(String eyebrowText, String title, String subtitle, String... features) {
        Div hero = new Div();
        hero.addClassName("auth-hero");

        Div top = new Div();
        top.addClassName("auth-hero-top");
        Image logo = new Image("/icons/logo.svg", "Logo SIP3K");
        logo.addClassName("auth-logo");
        Div brand = new Div();
        brand.addClassName("auth-brand");
        Span name = new Span("SIP3K");
        name.addClassName("auth-brand-name");
        Span caption = new Span("Smart P3K Inventory");
        caption.addClassName("auth-brand-caption");
        brand.add(name, caption);
        top.add(logo, brand);

        Div copy = new Div();
        copy.addClassName("auth-hero-copy");
        Span eyebrow = new Span(eyebrowText);
        eyebrow.addClassName("auth-eyebrow");
        H1 heading = new H1(title);
        heading.addClassName("auth-hero-title");
        Span text = new Span(subtitle);
        text.addClassName("auth-hero-subtitle");
        copy.add(eyebrow, heading, text);

        Div featureList = new Div();
        featureList.addClassName("auth-features");
        for (String feature : features) {
            featureList.add(featureRow(feature));
        }

        Div stats = new Div();
        stats.addClassName("auth-stats");
        stats.add(stat("5+", "Obat contoh"));
        stats.add(stat("AI", "Copilot"));
        stats.add(stat("24/7", "Monitoring"));

        Div footer = new Div();
        footer.addClassName("auth-hero-footer");
        footer.add(UiKit.icon(VaadinIcon.SHIELD, "auth-footer-icon"));
        footer.add(new Span("Aman, cepat, dan siap dipakai di asrama."));

        hero.add(top, copy, featureList, stats, footer);
        return hero;
    }

    private static Div featureRow(String text) {
        Div row = new Div();
        row.addClassName("auth-feature");
        Div check = new Div(UiKit.icon(VaadinIcon.CHECK, "auth-check-icon"));
        check.addClassName("auth-check");
        Span label = new Span(text);
        label.addClassName("auth-feature-text");
        row.add(check, label);
        return row;
    }

    private static Div stat(String value, String label) {
        Div stat = new Div();
        stat.addClassName("auth-stat");
        Span valueSpan = new Span(value);
        valueSpan.addClassName("auth-stat-value");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("auth-stat-label");
        stat.add(valueSpan, labelSpan);
        return stat;
    }

    static VerticalLayout formSide() {
        VerticalLayout side = new VerticalLayout();
        side.addClassName("auth-form-side");
        side.setSizeFull();
        side.setPadding(true);
        side.setSpacing(true);
        side.setAlignItems(FlexComponent.Alignment.CENTER);
        side.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        return side;
    }

    static VerticalLayout card() {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("auth-card");
        card.setWidth("430px");
        card.setPadding(true);
        card.setSpacing(true);
        return card;
    }

    static Div heading(String kickerText, String titleText, String subtitleText) {
        Div heading = new Div();
        heading.addClassName("auth-card-heading");
        Span kicker = new Span(kickerText);
        kicker.addClassName("auth-kicker");
        Span title = new Span(titleText);
        title.addClassName("auth-card-title");
        Span subtitle = new Span(subtitleText);
        subtitle.addClassName("auth-card-subtitle");
        heading.add(kicker, title, subtitle);
        return heading;
    }

    static Div demoBox(String username, String password, Runnable fillAction) {
        Div box = new Div();
        box.addClassName("auth-demo");
        Div copy = new Div();
        copy.addClassName("auth-demo-copy");
        Span label = new Span("Akun demo");
        label.addClassName("auth-demo-label");
        Span value = new Span(username + " / " + password);
        value.addClassName("auth-demo-value");
        copy.add(label, value);
        com.vaadin.flow.component.button.Button fill =
                new com.vaadin.flow.component.button.Button("Isi otomatis", event -> fillAction.run());
        fill.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_SMALL,
                com.vaadin.flow.component.button.ButtonVariant.LUMO_TERTIARY);
        fill.addClassName("auth-demo-button");
        box.add(copy, fill);
        return box;
    }
}
