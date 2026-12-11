package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.AuthSession;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AiProcurementUseCase;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Dialog AI Copilot: preview rekomendasi pengadaan secara asinkron,
 * lengkap dengan prompt cepat, ringkasan, dan aksi terapkan.
 */
public class AiProcurementDialog extends Dialog {

    private final AiProcurementUseCase aiUseCase;
    private final ExecutorService executor;
    private final Runnable onApplied;

    private final TextArea prompt = new TextArea();
    private final Button generate = new Button("Analisis dengan AI");
    private final ProgressBar progress = new ProgressBar();
    private final Grid<ProcurementSuggestion> preview = new Grid<>(ProcurementSuggestion.class, false);
    private final Button apply = new Button("Terapkan");
    private final Span status = new Span();
    private final Div statusRow = new Div();
    private final Span summaryCount = new Span("0");
    private final Span summaryQuantity = new Span("0");
    private final Div summary = new Div();
    private List<ProcurementSuggestion> suggestions = List.of();

    public AiProcurementDialog(AiProcurementUseCase aiUseCase, ExecutorService executor, Runnable onApplied) {
        this.aiUseCase = aiUseCase;
        this.executor = executor;
        this.onApplied = onApplied;

        addClassName("app-dialog");
        addClassName("ai-dialog");
        setHeaderTitle("AI Procurement Copilot");
        setWidth("900px");

        add(buildIntro());
        add(buildPromptArea());
        add(buildStatusRow());
        add(buildSummary());
        add(buildPreview());
        buildFooter();
    }

    private Div buildIntro() {
        Div intro = new Div();
        intro.addClassName("ai-dialog-intro");
        Div orb = new Div(UiKit.icon(VaadinIcon.MAGIC, "ai-dialog-orb-icon"));
        orb.addClassName("ai-dialog-orb");
        Div copy = new Div();
        copy.addClassName("ai-dialog-copy");
        Span title = new Span("Biarkan AI menyusun rencana pengadaan Anda");
        title.addClassName("ai-dialog-title");
        Span text = new Span("AI membaca stok kritis, stok minimum, dan tanggal kedaluwarsa. "
                + "Preview di bawah bisa Anda periksa sebelum diterapkan.");
        text.addClassName("ai-dialog-text");
        copy.add(title, text);
        intro.add(orb, copy);
        return intro;
    }

    private Div buildPromptArea() {
        prompt.setLabel("Apa yang ingin Anda rencanakan?");
        prompt.setWidthFull();
        prompt.setMinHeight("96px");
        prompt.setValue("Rekomendasi pengadaan bulan ini untuk stok menipis dan obat mendekati kedaluwarsa");
        prompt.addClassName("ai-prompt");

        Div chips = new Div();
        chips.addClassName("ai-chips");
        chips.add(chip("Stok menipis", "Fokus pada obat dengan stok di bawah minimum"));
        chips.add(chip("Kedaluwarsa dekat", "Prioritaskan obat yang mendekati kedaluwarsa"));
        chips.add(chip("Pengadaan bulan ini", "Susun rencana pengadaan bulanan yang seimbang"));

        generate.setWidthFull();
        generate.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        generate.setIcon(UiKit.icon(VaadinIcon.MAGIC, "button-icon"));
        generate.addClickListener(event -> runGenerate());

        Div area = new Div(chips, prompt, generate);
        area.addClassName("ai-prompt-area");
        return area;
    }

    private Button chip(String label, String promptText) {
        Button button = new Button(label, event -> {
            prompt.setValue(promptText);
            prompt.focus();
        });
        button.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        button.addClassName("ai-chip");
        return button;
    }

    private Div buildStatusRow() {
        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();
        progress.addClassName("ai-progress");

        status.addClassName("ai-status-text");
        status.setText("Siap menganalisis. Klik tombol di atas untuk memulai.");
        statusRow.addClassName("ai-status-row");
        statusRow.add(progress, status);
        return statusRow;
    }

    private Div buildSummary() {
        summary.addClassName("ai-summary");
        summary.add(summaryTile(VaadinIcon.LIGHTBULB, "Rekomendasi", summaryCount, "blue"));
        summary.add(summaryTile(VaadinIcon.CUBES, "Total saran unit", summaryQuantity, "violet"));
        summary.setVisible(false);
        return summary;
    }

    private Div summaryTile(VaadinIcon symbol, String label, Span value, String tone) {
        Div tile = new Div();
        tile.addClassName("ai-summary-tile");
        tile.addClassName("tone-" + tone);
        Div iconWrap = new Div(UiKit.icon(symbol, "summary-icon"));
        iconWrap.addClassName("summary-icon-wrap");
        Div text = new Div();
        text.addClassName("summary-text");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("summary-label");
        value.addClassName("summary-value");
        text.add(labelSpan, value);
        tile.add(iconWrap, text);
        return tile;
    }

    private Grid<ProcurementSuggestion> buildPreview() {
        preview.addClassName("ai-preview-grid");
        preview.addComponentColumn(suggestion -> {
            Div cell = new Div();
            cell.addClassName("ai-suggestion-name");
            Span name = new Span(suggestion.name());
            name.addClassName("ai-suggestion-title");
            Span category = new Span(suggestion.category() + " • " + suggestion.unit());
            category.addClassName("ai-suggestion-meta");
            cell.add(name, category);
            return cell;
        }).setHeader("Obat").setWidth("210px").setFlexGrow(1);
        preview.addComponentColumn(suggestion -> {
            Span quantity = UiKit.badge("+" + suggestion.suggestedQuantity(), "safe");
            quantity.addClassName("ai-quantity");
            return quantity;
        }).setHeader("Saran").setWidth("90px");
        preview.addColumn(ProcurementSuggestion::reason).setHeader("Alasan AI").setAutoWidth(true);
        preview.setHeight("240px");
        return preview;
    }

    private HorizontalLayout buildFooter() {
        Button close = new Button("Tutup", event -> close());
        close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        apply.setEnabled(false);
        apply.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        apply.setIcon(UiKit.icon(VaadinIcon.CHECK, "button-icon"));
        apply.addClickListener(event -> applySuggestions());

        HorizontalLayout footer = new HorizontalLayout(close, apply);
        footer.setWidthFull();
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.addClassName("ai-footer");
        getFooter().add(footer);
        return footer;
    }

    private void runGenerate() {
        String promptValue = prompt.getValue();
        if (promptValue == null || promptValue.isBlank()) {
            ViewSupport.error("Prompt wajib diisi");
            return;
        }
        generate.setEnabled(false);
        apply.setEnabled(false);
        summary.setVisible(false);
        preview.setItems(List.of());
        progress.setVisible(true);
        status.setText("AI sedang membaca inventaris dan menyusun rekomendasi...");
        statusRow.addClassName("is-loading");
        suggestions = List.of();

        CompletableFuture.supplyAsync(() -> aiUseCase.generate(promptValue), executor)
                .whenComplete((result, throwable) ->
                        getUI().ifPresent(ui -> ui.access(() -> handleResult(result, throwable))));
    }

    private void handleResult(List<ProcurementSuggestion> result, Throwable throwable) {
        progress.setVisible(false);
        statusRow.removeClassName("is-loading");
        generate.setEnabled(true);
        if (throwable != null) {
            Throwable cause = throwable.getCause() == null ? throwable : throwable.getCause();
            String message = cause.getMessage() == null ? "Generate AI gagal" : cause.getMessage();
            status.setText("Gagal menganalisis: " + message);
            ViewSupport.error(message);
            return;
        }
        suggestions = result;
        preview.setItems(result);
        apply.setEnabled(true);
        summaryCount.setText(String.valueOf(result.size()));
        summaryQuantity.setText(String.valueOf(result.stream()
                .mapToInt(ProcurementSuggestion::suggestedQuantity).sum()));
        summary.setVisible(true);
        status.setText(result.size() + " rekomendasi siap ditinjau. Periksa lalu klik Terapkan.");
        apply.setText("Terapkan " + result.size() + " rekomendasi");
    }

    private void applySuggestions() {
        User user = AuthSession.currentUser().orElse(null);
        try {
            int applied = aiUseCase.apply(suggestions, user);
            ViewSupport.success(applied + " rekomendasi berhasil diterapkan");
            close();
            onApplied.run();
        } catch (DomainException exception) {
            ViewSupport.error(exception.getMessage());
        }
    }
}