package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.component.page.Viewport;

/**
 * Konfigurasi shell Vaadin: tema Lumo (default Vaadin 25), stylesheet aplikasi, dan viewport responsif.
 * Push diperlukan agar hasil analisis AI dari background thread langsung tampil di browser.
 */
@Push
@StyleSheet("styles.css")
@Viewport("width=device-width, initial-scale=1, viewport-fit=cover")
@Meta(name = "theme-color", content = "#0F172A")
@Meta(name = "description", content = "SIP3K - Sistem Monitoring Stok Obat P3K dengan AI Copilot")
public class AppShell implements AppShellConfigurator {
}
