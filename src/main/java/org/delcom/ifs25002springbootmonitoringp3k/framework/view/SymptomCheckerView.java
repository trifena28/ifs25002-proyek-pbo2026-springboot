package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.AuthSession;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.RouteGuard;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.StockMovementUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.SymptomCheckerUseCase;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Halaman konsultasi gejala: pengguna menulis keluhan, AI menyaring obat
 * yang relevan, lalu pengguna bisa mencatat pemakaian jika stok tersedia.
 */
@Route(value = "ai-checker", layout = MainLayout.class)
public class SymptomCheckerView extends VerticalLayout implements BeforeEnterObserver {

    private final SymptomCheckerUseCase symptomCheckerUseCase;
    private final MedicineUseCase medicineUseCase;
    private final StockMovementUseCase movementUseCase;
    private final ExecutorService executor;

    private final TextArea symptoms = new TextArea();
    private final Button analyze = new Button("Analisis Gejala");
    private final ProgressBar progress = new ProgressBar();
    private final Div statusRow = new Div();
    private final Span status = new Span();
    private final Div results = new Div();
    private final Span resultCount = new Span("0");
    private final Span inventoryCount = new Span("0");
    private List<SymptomRecommendation> recommendations = List.of();
    private String lastSymptoms = "";

    public SymptomCheckerView(SymptomCheckerUseCase symptomCheckerUseCase,
                              MedicineUseCase medicineUseCase,
                              StockMovementUseCase movementUseCase,
                              ExecutorService executor) {
        this.symptomCheckerUseCase = symptomCheckerUseCase;
        this.medicineUseCase = medicineUseCase;
        this.movementUseCase = movementUseCase;
        this.executor = executor;

        addClassName("dashboard-page");
        setPadding(false);
        setSpacing(false);

        add(buildHero());
        add(buildBody());
        showEmptyResults();
    }

    private Div buildHero() {
        Div hero = new Div();
        hero.addClassName("page-hero");

        Div copy = new Div();
        copy.addClassName("hero-copy");
        Span eyebrow = new Span("AI HEALTH ASSISTANT");
        eyebrow.addClassName("hero-eyebrow");
        H1 title = new H1("Ceritakan gejalanya, AI bantu pilih obatnya");
        title.addClassName("hero-title");
        Span subtitle = new Span("Tulis keluhan yang Anda rasakan. AI akan mencocokkan gejala dengan "
                + "obat yang tersedia di katalog P3K, lengkap dengan dosis umum dan peringatannya.");
        subtitle.addClassName("hero-subtitle");
        copy.add(eyebrow, title, subtitle);

        Div side = new Div();
        side.addClassName("hero-side");
        Div chip = new Div(UiKit.icon(VaadinIcon.STETHOSCOPE, "hero-date-icon"));
        chip.addClassName("hero-chip");
        chip.add(new Span("Analisis gejala"));
        Div aiChip = new Div(UiKit.icon(VaadinIcon.MAGIC, "hero-ai-icon"));
        aiChip.addClassName("hero-chip");
        aiChip.addClassName("hero-chip-ai");
        aiChip.add(new Span("AI siap membantu"));
        side.add(chip, aiChip);

        hero.add(copy, side);
        return hero;
    }

    private Div buildBody() {
        Div formCard = new Div();
        formCard.addClassName("section-card");
        formCard.addClassName("symptom-form-card");
        formCard.add(UiKit.sectionHeading("Konsultasi Gejala",
                "Semakin detail keluhan, semakin relevan saran yang diberikan."));
        formCard.add(buildIntro());

        Div chips = new Div();
        chips.addClassName("ai-chips");
        chips.add(symptomChip("Demam & sakit kepala", "Demam sejak kemarin, sakit kepala, dan badan terasa pegal"));
        chips.add(symptomChip("Batuk, pilek, flu", "Batuk berdahak, pilek, bersin, dan tenggorokan sakit"));
        chips.add(symptomChip("Maag & mual", "Perut terasa kembung, mual, dan nyeri lambung"));
        chips.add(symptomChip("Diare", "Diare sejak pagi dan badan terasa lemas"));
        chips.add(symptomChip("Luka & lecet", "Luka lecet di lutut dan sedikit berdarah"));
        chips.add(symptomChip("Gatal & alergi", "Kulit gatal dan muncul ruam kemerahan"));
        formCard.add(chips);

        symptoms.setLabel("Gejala yang Anda rasakan");
        symptoms.setPlaceholder("Contoh: demam sejak kemarin, sakit kepala, dan tenggorokan sedikit sakit...");
        symptoms.setWidthFull();
        symptoms.setMinHeight("132px");
        symptoms.setMaxLength(SymptomCheckerUseCase.MAX_SYMPTOM_LENGTH);
        symptoms.addClassName("symptom-textarea");
        formCard.add(symptoms);

        analyze.setWidthFull();
        analyze.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        analyze.setIcon(UiKit.icon(VaadinIcon.MAGIC, "button-icon"));
        analyze.addClickListener(event -> runAnalyze());
        formCard.add(analyze);

        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setWidthFull();
        progress.addClassName("ai-progress");
        status.addClassName("ai-status-text");
        status.setText("Tulis gejala, lalu klik Analisis Gejala.");
        statusRow.addClassName("ai-status-row");
        statusRow.add(progress, status);
        formCard.add(statusRow);

        Div resultHead = new Div();
        resultHead.addClassName("section-card-head");
        resultHead.addClassName("symptom-result-head");
        resultHead.add(UiKit.sectionHeading("Saran Obat",
                "Periksa dosis dan peringatan sebelum digunakan."));
        resultCount.addClassName("badge");
        resultCount.addClassName("badge-info");
        resultHead.add(resultCount);
        formCard.add(resultHead);

        results.addClassName("symptom-results");
        formCard.add(results);

        Div sideStack = new Div(buildSafetyCard(), buildHowItWorksCard());
        sideStack.addClassName("side-stack");

        Div columns = new Div(formCard, sideStack);
        columns.addClassName("dashboard-columns");
        return columns;
    }

    private Div buildIntro() {
        Div intro = new Div();
        intro.addClassName("dialog-intro");
        intro.addClassName("symptom-intro");
        Div iconWrap = new Div(UiKit.icon(VaadinIcon.STETHOSCOPE, "dialog-intro-icon"));
        iconWrap.addClassName("dialog-intro-icon-wrap");
        Div copy = new Div();
        copy.addClassName("dialog-intro-copy");
        Span title = new Span("AI mendengarkan keluhan Anda");
        title.addClassName("dialog-intro-title");
        Span text = new Span("Sebutkan gejala utama, sudah berapa lama, dan hal lain yang menyertainya. "
                + "AI akan memprioritaskan obat yang tersedia di P3K.");
        text.addClassName("dialog-intro-text");
        copy.add(title, text);
        intro.add(iconWrap, copy);
        return intro;
    }

    private Div buildSafetyCard() {
        Div card = new Div();
        card.addClassName("section-card");
        card.addClassName("ai-tips-card");
        card.add(UiKit.sectionHeading("Peringatan Penting",
                "AI membantu, bukan menggantikan dokter."));

        Div list = new Div();
        list.addClassName("symptom-side-list");
        list.add(safetyRow(VaadinIcon.WARNING, "Ini bukan diagnosis medis. Segera ke dokter bila gejala berat, "
                + "berlangsung lama, atau disertai sesak napas."));
        list.add(safetyRow(VaadinIcon.LOCK, "Jangan mencampur beberapa obat tanpa petunjuk tenaga kesehatan."));
        list.add(safetyRow(VaadinIcon.CLIPBOARD_CHECK, "Ikuti dosis pada label. Perhatikan peringatan dan "
                + "reaksi alergi."));
        card.add(list);
        Span note = new Span("Untuk anak, ibu hamil, dan pengguna obat rutin, konsultasikan dulu ke dokter.");
        note.addClassName("tips-note");
        card.add(note);
        return card;
    }

    private Div buildHowItWorksCard() {
        Div card = new Div();
        card.addClassName("section-card");
        card.add(UiKit.sectionHeading("Cara Kerja", "Tiga langkah sederhana."));

        Div tips = new Div();
        tips.addClassName("tips-list");
        tips.add(tip("1", "Tulis gejala dengan bahasa sehari-hari, tanpa perlu istilah medis."));
        tips.add(tip("2", "AI mencocokkan keluhan dengan obat di katalog dan stok yang tersedia."));
        tips.add(tip("3", "Baca saran, lalu catat pemakaian agar stok dan riwayat tetap rapi."));
        card.add(tips);

        Div stockPill = new Div();
        stockPill.addClassName("symptom-stock-pill");
        stockPill.add(UiKit.icon(VaadinIcon.PACKAGE, "symptom-stock-icon"));
        Span label = new Span("Obat di katalog: ");
        label.addClassName("symptom-stock-label");
        inventoryCount.addClassName("symptom-stock-value");
        stockPill.add(label, inventoryCount);
        card.add(stockPill);
        return card;
    }

    private Div safetyRow(VaadinIcon symbol, String text) {
        Div row = new Div();
        row.addClassName("symptom-side-item");
        Div iconWrap = new Div(UiKit.icon(symbol, "symptom-side-icon"));
        iconWrap.addClassName("symptom-side-icon-wrap");
        Span copy = new Span(text);
        copy.addClassName("symptom-side-text");
        row.add(iconWrap, copy);
        return row;
    }

    private Div tip(String number, String text) {
        Div row = new Div();
        row.addClassName("tip-row");
        Span badge = new Span(number);
        badge.addClassName("tip-number");
        Span copy = new Span(text);
        copy.addClassName("tip-text");
        row.add(badge, copy);
        return row;
    }

    private Button symptomChip(String label, String text) {
        Button chip = new Button(label, event -> {
            symptoms.setValue(text);
            symptoms.focus();
        });
        chip.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        chip.addClassName("ai-chip");
        return chip;
    }

    private void runAnalyze() {
        String value = symptoms.getValue();
        if (value == null || value.isBlank()) {
            ViewSupport.error("Ceritakan gejala yang Anda rasakan terlebih dahulu");
            return;
        }
        lastSymptoms = value.trim();
        analyze.setEnabled(false);
        progress.setVisible(true);
        statusRow.addClassName("is-loading");
        status.setText("AI sedang menganalisis gejala dan mencocokkan stok obat...");
        results.removeAll();
        resultCount.setText("0");

        CompletableFuture.supplyAsync(() -> symptomCheckerUseCase.analyze(value), executor)
                .whenComplete((result, throwable) ->
                        getUI().ifPresent(ui -> ui.access(() -> handleResult(result, throwable))));
    }

    private void handleResult(List<SymptomRecommendation> result, Throwable throwable) {
        progress.setVisible(false);
        statusRow.removeClassName("is-loading");
        analyze.setEnabled(true);
        if (throwable != null) {
            Throwable cause = throwable.getCause() == null ? throwable : throwable.getCause();
            String message = cause.getMessage() == null ? "Analisis AI gagal" : cause.getMessage();
            status.setText("Gagal menganalisis: " + message);
            ViewSupport.error(message);
            showEmptyResults();
            return;
        }
        recommendations = result == null ? List.of() : result;
        renderResults();
        status.setText(recommendations.size()
                + " saran obat siap ditinjau. Baca dosis dan peringatannya dengan saksama.");
    }

    private void renderResults() {
        results.removeAll();
        resultCount.setText(String.valueOf(recommendations.size()));
        if (recommendations.isEmpty()) {
            showEmptyResults();
            return;
        }
        recommendations.forEach(recommendation -> results.add(recommendationCard(recommendation)));
    }

    private Div recommendationCard(SymptomRecommendation recommendation) {
        Div card = new Div();
        card.addClassName("symptom-result-card");

        Div top = new Div();
        top.addClassName("symptom-result-top");
        Div iconWrap = new Div(UiKit.icon(VaadinIcon.PILLS, "symptom-result-icon"));
        iconWrap.addClassName("symptom-result-icon-wrap");
        Div copy = new Div();
        copy.addClassName("symptom-result-copy");
        Span name = new Span(recommendation.medicineName());
        name.addClassName("symptom-result-name");
        Div meta = new Div();
        meta.addClassName("symptom-result-meta");
        meta.add(UiKit.badge(recommendation.category(), "category"));
        if (recommendation.isAvailable()) {
            meta.add(UiKit.badge(recommendation.availableStock() + " " + recommendation.unit()
                    + " tersedia", "safe"));
        } else {
            meta.add(UiKit.badge("Tidak ada di stok", "neutral"));
        }
        copy.add(name, meta);
        top.add(iconWrap, copy);

        Div dosage = detailRow(VaadinIcon.CLOCK, "Dosis umum", recommendation.dosage());
        Div reason = new Div(recommendation.reason());
        reason.addClassName("symptom-reason");

        Div actions = new Div();
        actions.addClassName("symptom-result-actions");
        if (recommendation.isAvailable()) {
            Button use = new Button("Catat pemakaian",
                    UiKit.icon(VaadinIcon.CHECK_CIRCLE, "button-icon"),
                    event -> confirmConsumption(recommendation));
            use.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
            actions.add(use);
        } else {
            Span unavailable = new Span("Belum tersedia. Tambahkan ke katalog jika ingin mencatat pemakaian.");
            unavailable.addClassName("symptom-unavailable");
            actions.add(unavailable);
        }

        card.add(top, dosage, reason);
        if (recommendation.warning() != null && !recommendation.warning().isBlank()) {
            Div warning = new Div(UiKit.icon(VaadinIcon.WARNING, "symptom-warning-icon"),
                    new Span(recommendation.warning()));
            warning.addClassName("symptom-warning");
            card.add(warning);
        }
        card.add(actions);
        return card;
    }

    private Div detailRow(VaadinIcon symbol, String label, String value) {
        Div row = new Div();
        row.addClassName("symptom-detail-row");
        Div iconWrap = new Div(UiKit.icon(symbol, "symptom-detail-icon"));
        iconWrap.addClassName("symptom-detail-icon-wrap");
        Div copy = new Div();
        copy.addClassName("symptom-detail-copy");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("symptom-detail-label");
        Span valueSpan = new Span(value);
        valueSpan.addClassName("symptom-detail-value");
        copy.add(labelSpan, valueSpan);
        row.add(iconWrap, copy);
        return row;
    }

    private void confirmConsumption(SymptomRecommendation recommendation) {
        Medicine medicine = findMedicine(recommendation.medicineName());
        if (medicine == null) {
            ViewSupport.error("Obat tidak ditemukan di katalog");
            return;
        }
        Dialog dialog = new Dialog();
        dialog.addClassName("app-dialog");
        dialog.setHeaderTitle("Catat pemakaian?");
        dialog.add(new Span("Catat pemakaian 1 " + medicine.unit() + " " + medicine.name()
                + " atas saran AI gejala. Stok akan berkurang satu unit."));
        Button cancel = new Button("Batal", event -> dialog.close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button confirm = new Button("Catat pemakaian", event -> {
            try {
                User user = AuthSession.currentUser().orElse(null);
                movementUseCase.record(medicine.id(), MovementType.OUT, 1,
                        "Pemakaian via AI Cek Gejala: " + lastSymptoms, null, user);
                ViewSupport.success("Pemakaian " + medicine.name() + " berhasil dicatat");
                dialog.close();
                refreshStocks();
            } catch (DomainException exception) {
                ViewSupport.error(exception.getMessage());
            }
        });
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private void refreshStocks() {
        recommendations = recommendations.stream()
                .map(recommendation -> {
                    Medicine medicine = findMedicine(recommendation.medicineName());
                    return medicine == null
                            ? recommendation.withAvailability(0)
                            : recommendation.withInventory(medicine);
                })
                .toList();
        renderResults();
    }

    private Medicine findMedicine(String name) {
        return medicineUseCase.search(name, null, MedicineSort.NAME).stream().findFirst().orElse(null);
    }

    private void showEmptyResults() {
        results.removeAll();
        Div empty = new Div();
        empty.addClassName("symptom-empty");
        Div iconWrap = new Div(UiKit.icon(VaadinIcon.CLIPBOARD_PULSE, "symptom-empty-icon"));
        iconWrap.addClassName("symptom-empty-icon-wrap");
        Span title = new Span("Belum ada saran obat");
        title.addClassName("symptom-empty-title");
        Span text = new Span("Tulis gejala di atas lalu klik Analisis Gejala. "
                + "AI akan menampilkan saran yang bisa langsung Anda tinjau.");
        text.addClassName("symptom-empty-text");
        empty.add(iconWrap, title, text);
        results.add(empty);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteGuard.requireLogin(event)) {
            return;
        }
        inventoryCount.setText(String.valueOf(
                medicineUseCase.search(null, null, MedicineSort.NAME).size()));
    }
}
