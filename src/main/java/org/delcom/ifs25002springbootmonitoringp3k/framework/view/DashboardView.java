package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter.DashboardData;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter.DashboardPresenter;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.InventorySummary;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.FileStorage;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.AuthSession;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.RouteGuard;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AiProcurementUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.StockMovementUseCase;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;

@Route(value = "", layout = MainLayout.class)
public class DashboardView extends VerticalLayout implements BeforeEnterObserver {

    private static final String ALL_CATEGORIES = "Semua kategori";
    private static final int EXPIRY_WINDOW_DAYS = 30;
    private static final DateTimeFormatter MOVEMENT_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID"));

    private final DashboardPresenter presenter;
    private final MedicineUseCase medicineUseCase;
    private final StockMovementUseCase movementUseCase;
    private final AiProcurementUseCase aiUseCase;
    private final FileStorage fileStorage;
    private final ExecutorService aiExecutor;

    private final StatCard totalTypes = new StatCard("Total Jenis Obat", VaadinIcon.PACKAGE,
            "blue", "Varian obat di katalog");
    private final StatCard totalUnits = new StatCard("Total Unit", VaadinIcon.CUBES,
            "violet", "Seluruh stok tersedia");
    private final StatCard lowStock = new StatCard("Stok Menipis", VaadinIcon.WARNING,
            "amber", "Perlu restock segera");
    private final StatCard expiring = new StatCard("Kedaluwarsa Dekat", VaadinIcon.CALENDAR,
            "rose", "Dalam 30 hari ke depan");

    private final TextField search = new TextField();
    private final Select<String> categoryFilter = new Select<>();
    private final Select<MedicineSort> sortSelect = new Select<>();
    private final Grid<Medicine> medicineGrid = new Grid<>(Medicine.class, false);
    private final Grid<StockMovement> movementGrid = new Grid<>(StockMovement.class, false);
    private final Span insightHeadline = new Span();
    private final Span insightDetail = new Span();
    private final Div priorityList = new Div();
    private final List<Button> adminOnlyButtons = new ArrayList<>();
    private boolean refreshing;

    public DashboardView(DashboardPresenter presenter,
                         MedicineUseCase medicineUseCase,
                         StockMovementUseCase movementUseCase,
                         AiProcurementUseCase aiUseCase,
                         FileStorage fileStorage,
                         ExecutorService aiExecutor) {
        this.presenter = presenter;
        this.medicineUseCase = medicineUseCase;
        this.movementUseCase = movementUseCase;
        this.aiUseCase = aiUseCase;
        this.fileStorage = fileStorage;
        this.aiExecutor = aiExecutor;

        setPadding(false);
        setSpacing(false);
        addClassName("dashboard-page");

        configureMedicineGrid();
        configureMovementGrid();

        add(buildHero());
        add(buildStats());
        add(buildInsightBanner());
        add(buildContent());
        add(buildMovementCard());
    }

    private Div buildHero() {
        User user = AuthSession.currentUser().orElse(null);
        String name = user == null ? "Sahabat P3K" : UiKit.firstName(user.fullName());

        Div hero = new Div();
        hero.addClassName("page-hero");

        Div copy = new Div();
        copy.addClassName("hero-copy");
        Span eyebrow = new Span("P3K DIGITAL • ASRAMA SEHAT");
        eyebrow.addClassName("hero-eyebrow");
        H1 greeting = new H1("Halo, " + name + " 👋");
        greeting.addClassName("hero-title");
        Span subtitle = new Span("Semua stok, pergerakan, rekomendasi pengadaan, dan konsultasi gejala "
                + "ada dalam satu tempat. AI siap membantu Anda mengambil keputusan hari ini.");
        subtitle.addClassName("hero-subtitle");
        copy.add(eyebrow, greeting, subtitle);

        Div side = new Div();
        side.addClassName("hero-side");
        Div dateCard = new Div(UiKit.icon(VaadinIcon.CALENDAR_CLOCK, "hero-date-icon"));
        dateCard.addClassName("hero-chip");
        Span dateText = new Span(UiKit.formatToday());
        dateCard.add(dateText);

        Div aiChip = new Div(UiKit.icon(VaadinIcon.MAGIC, "hero-ai-icon"));
        aiChip.addClassName("hero-chip");
        aiChip.addClassName("hero-chip-ai");
        aiChip.add(new Span("AI Copilot siap"));

        side.add(dateCard, aiChip);

        hero.add(copy, side);
        return hero;
    }

    private Div buildStats() {
        Div grid = new Div(totalTypes, totalUnits, lowStock, expiring);
        grid.addClassName("stat-grid");
        return grid;
    }

    private Div buildInsightBanner() {
        Div banner = new Div();
        banner.addClassName("ai-banner");

        Div orb = new Div(UiKit.icon(VaadinIcon.MAGIC, "ai-orb-icon"));
        orb.addClassName("ai-orb");

        Div copy = new Div();
        copy.addClassName("ai-banner-copy");
        Span label = new Span("AI INVENTORY INSIGHT");
        label.addClassName("ai-banner-label");
        insightHeadline.addClassName("ai-banner-title");
        insightHeadline.setText("Menganalisis inventaris...");
        insightDetail.addClassName("ai-banner-text");
        copy.add(label, insightHeadline, insightDetail);

        Div actions = new Div();
        actions.addClassName("ai-banner-actions");
        Button symptom = new Button("Cek Gejala", UiKit.icon(VaadinIcon.STETHOSCOPE, "button-icon"),
                event -> UI.getCurrent().navigate("ai-checker"));
        symptom.addClassName("ai-primary-button");
        Button focus = new Button("Lihat stok kritis", UiKit.icon(VaadinIcon.ARROW_DOWN, "button-icon"),
                event -> focusCriticalStock());
        focus.addClassName("ai-ghost-button");
        Button copilot = new Button("Buka AI Copilot", UiKit.icon(VaadinIcon.MAGIC, "button-icon"),
                event -> openAiDialog());
        copilot.addClassName("ai-ghost-button");
        adminOnlyButtons.add(copilot);
        actions.add(symptom, focus, copilot);

        banner.add(orb, copy, actions);
        return banner;
    }

    private Div buildContent() {
        Div inventoryCard = new Div();
        inventoryCard.addClassName("section-card");
        inventoryCard.addClassName("inventory-card");

        Div header = new Div();
        header.addClassName("section-card-head");
        header.add(UiKit.sectionHeading("Katalog Obat P3K",
                "Cari, filter, dan kelola seluruh persediaan dalam satu tabel."));
        header.add(buildToolbar());
        inventoryCard.add(header, medicineGrid);

        Div priorityCard = new Div();
        priorityCard.addClassName("section-card");
        priorityCard.addClassName("side-card");
        priorityCard.add(UiKit.sectionHeading("Prioritas Restock",
                "Diurutkan dari tingkat risiko tertinggi."));
        priorityList.addClassName("priority-list");
        priorityCard.add(priorityList);

        Div tipsCard = new Div();
        tipsCard.addClassName("section-card");
        tipsCard.addClassName("side-card");
        tipsCard.addClassName("ai-tips-card");
        tipsCard.add(UiKit.sectionHeading("Cara Kerja AI", "Tiga langkah, keputusan lebih cepat."));
        Div tips = new Div();
        tips.addClassName("tips-list");
        tips.add(tip("1", "AI membaca stok kritis, minimum stok, dan tanggal kedaluwarsa."));
        tips.add(tip("2", "Rekomendasi pengadaan disusun otomatis dan bisa dipreview dulu."));
        tips.add(tip("3", "Klik Terapkan untuk menambah stok atau membuat obat baru."));
        tipsCard.add(tips);
        Span local = new Span("Tanpa API key? AI tetap berjalan dalam mode lokal cerdas.");
        local.addClassName("tips-note");
        tipsCard.add(local);

        Div sideStack = new Div(priorityCard, buildSymptomPromoCard(), tipsCard);
        sideStack.addClassName("side-stack");
        Div columns = new Div(inventoryCard, sideStack);
        columns.addClassName("dashboard-columns");
        return columns;
    }

    private Div buildSymptomPromoCard() {
        Div card = new Div();
        card.addClassName("section-card");
        card.addClassName("ai-tips-card");
        card.addClassName("symptom-promo-card");
        card.add(UiKit.sectionHeading("AI Cek Gejala",
                "Ceritakan keluhan, AI carikan obatnya."));
        Span text = new Span("Cocokkan gejala dengan stok P3K dan dapatkan dosis umum plus peringatan.");
        text.addClassName("symptom-promo-text");
        card.add(text);
        Button open = new Button("Mulai konsultasi",
                UiKit.icon(VaadinIcon.STETHOSCOPE, "button-icon"),
                event -> UI.getCurrent().navigate("ai-checker"));
        open.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        open.addClassName("symptom-promo-button");
        card.add(open);
        return card;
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

    private VerticalLayout buildMovementCard() {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("section-card");
        card.addClassName("movement-card");
        card.setPadding(false);
        card.setSpacing(false);
        card.add(UiKit.sectionHeading("Riwayat Pergerakan Saya",
                "Jejak stok masuk dan keluar yang Anda catat."));
        card.add(movementGrid);
        return card;
    }

    private HorizontalLayout buildToolbar() {
        search.setPlaceholder("Cari nama obat...");
        search.setClearButtonVisible(true);
        search.setPrefixComponent(UiKit.icon(VaadinIcon.SEARCH, "field-icon"));
        search.addClassName("toolbar-search");
        search.setWidth("240px");
        search.addValueChangeListener(event -> refresh());

        categoryFilter.setLabel("Kategori");
        categoryFilter.setWidth("180px");
        categoryFilter.addClassName("toolbar-field");
        categoryFilter.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                refresh();
            }
        });

        sortSelect.setLabel("Urutkan");
        sortSelect.setItems(MedicineSort.values());
        sortSelect.setItemLabelGenerator(MedicineSort::label);
        sortSelect.setValue(MedicineSort.NEWEST);
        sortSelect.setWidth("190px");
        sortSelect.addClassName("toolbar-field");
        sortSelect.addValueChangeListener(event -> refresh());

        Button addButton = new Button("Tambah Obat", UiKit.icon(VaadinIcon.PLUS, "button-icon"),
                event -> new MedicineFormDialog(null, medicineUseCase, fileStorage, this::refresh).open());
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.addClassName("toolbar-button");

        Button movementButton = new Button("Catat Stok", UiKit.icon(VaadinIcon.ARROW_UP, "button-icon"),
                event -> new MovementDialog(null, medicineUseCase, movementUseCase, fileStorage,
                        this::refresh).open());
        movementButton.addClassName("toolbar-button");
        movementButton.addThemeVariants(ButtonVariant.LUMO_CONTRAST);

        Button aiButton = new Button("Generate AI", UiKit.icon(VaadinIcon.MAGIC, "button-icon"),
                event -> openAiDialog());
        aiButton.addClassName("toolbar-button");
        aiButton.addClassName("toolbar-ai-button");
        adminOnlyButtons.add(aiButton);

        User user = AuthSession.currentUser().orElse(null);
        boolean admin = user != null && user.isAdmin();
        aiButton.setVisible(admin);

        HorizontalLayout toolbar = new HorizontalLayout(search, categoryFilter, sortSelect,
                addButton, movementButton, aiButton);
        toolbar.addClassName("toolbar");
        toolbar.setWidthFull();
        toolbar.setAlignItems(FlexComponent.Alignment.END);
        toolbar.setSpacing(true);
        return toolbar;
    }

    private void configureMedicineGrid() {
        medicineGrid.addClassName("medicine-grid");
        medicineGrid.addComponentColumn(this::medicineNameCell).setHeader("Obat")
                .setWidth("250px").setFlexGrow(1);
        medicineGrid.addComponentColumn(this::stockCell).setHeader("Stok").setWidth("150px");
        medicineGrid.addComponentColumn(this::expiryCell).setHeader("Kedaluwarsa").setWidth("175px");
        medicineGrid.addComponentColumn(this::imageCell).setHeader("Gambar").setWidth("90px");
        medicineGrid.addComponentColumn(this::actionsCell).setHeader("Aksi").setWidth("150px");
        medicineGrid.setHeight("430px");
    }

    private Div medicineNameCell(Medicine medicine) {
        Div cell = new Div();
        cell.addClassName("medicine-name-cell");
        Span name = new Span(medicine.name());
        name.addClassName("medicine-name");
        Div meta = new Div();
        meta.addClassName("medicine-meta");
        meta.add(UiKit.badge(medicine.category(), "category"));
        Span unit = new Span(medicine.unit());
        unit.addClassName("medicine-unit");
        meta.add(unit);
        cell.add(name, meta);
        return cell;
    }

    private Div stockCell(Medicine medicine) {
        Div cell = new Div();
        cell.addClassName("stock-cell");
        String tone;
        String label;
        if (medicine.stock() == 0) {
            tone = "critical";
            label = "Habis";
        } else if (medicine.isLowStock()) {
            tone = "low";
            label = "Menipis";
        } else {
            tone = "safe";
            label = "Aman";
        }
        Span count = new Span(String.valueOf(medicine.stock()));
        count.addClassName("stock-number");
        Span minimum = new Span("min " + medicine.minStock());
        minimum.addClassName("stock-minimum");
        Div text = new Div(count, minimum);
        text.addClassName("stock-text");
        cell.add(UiKit.badge(label, tone), text);
        return cell;
    }

    private Div expiryCell(Medicine medicine) {
        Div cell = new Div();
        cell.addClassName("expiry-cell");
        if (medicine.expiryDate() == null) {
            Span empty = new Span("Tanpa tanggal");
            empty.addClassName("muted-text");
            cell.add(empty);
            return cell;
        }
        LocalDate today = LocalDate.now();
        String tone;
        String label;
        if (medicine.expiryDate().isBefore(today)) {
            tone = "critical";
            label = "Kedaluwarsa";
        } else if (!medicine.expiryDate().isAfter(today.plusDays(EXPIRY_WINDOW_DAYS))) {
            tone = "low";
            label = "≤ 30 hari";
        } else {
            tone = "safe";
            label = "Aman";
        }
        Span date = new Span(UiKit.formatDate(medicine.expiryDate()));
        date.addClassName("expiry-date");
        cell.add(UiKit.badge(label, tone), date);
        return cell;
    }

    private Div imageCell(Medicine medicine) {
        Div cell = new Div();
        cell.addClassName("image-cell");
        if (medicine.imagePath() == null) {
            Div placeholder = new Div(UiKit.icon(VaadinIcon.PICTURE, "thumb-placeholder-icon"));
            placeholder.addClassName("thumb-placeholder");
            cell.add(placeholder);
            return cell;
        }
        Image image = new Image(ViewSupport.imageUrl(medicine.imagePath()), medicine.name());
        image.addClassName("grid-thumb");
        Button preview = new Button(image, event -> new ImagePreviewDialog(medicine).open());
        preview.addClassName("thumb-button");
        preview.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        cell.add(preview);
        return cell;
    }

    private Div actionsCell(Medicine medicine) {
        Div actions = new Div();
        actions.addClassName("row-actions");
        User user = AuthSession.currentUser().orElse(null);
        if (user == null) {
            Span readOnly = new Span("Lihat");
            readOnly.addClassName("muted-text");
            actions.add(readOnly);
            return actions;
        }
        Button edit = new Button(UiKit.icon(VaadinIcon.EDIT, null),
                event -> new MedicineFormDialog(medicine, medicineUseCase, fileStorage, this::refresh).open());
        edit.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        edit.addClassName("icon-button");
        edit.getElement().setProperty("title", "Edit obat");

        Button restock = new Button(UiKit.icon(VaadinIcon.PLUS, null),
                event -> new MovementDialog(medicine, medicineUseCase, movementUseCase, fileStorage,
                        this::refresh).open());
        restock.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        restock.addClassName("icon-button");
        restock.getElement().setProperty("title", "Catat stok");

        Button delete = new Button(UiKit.icon(VaadinIcon.TRASH, null),
                event -> confirmDelete(medicine));
        delete.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        delete.addClassName("icon-button");
        delete.getElement().setProperty("title", "Hapus obat");

        actions.add(edit, restock, delete);
        return actions;
    }

    private void configureMovementGrid() {
        movementGrid.addClassName("movement-grid");
        movementGrid.addComponentColumn(this::movementTimeCell).setHeader("Waktu").setWidth("170px");
        movementGrid.addColumn(StockMovement::medicineName).setHeader("Obat").setAutoWidth(true);
        movementGrid.addComponentColumn(this::movementTypeCell).setHeader("Tipe").setWidth("120px");
        movementGrid.addComponentColumn(this::movementQuantityCell).setHeader("Jumlah").setWidth("100px");
        movementGrid.addColumn(movement -> movement.note() == null ? "-" : movement.note())
                .setHeader("Catatan").setAutoWidth(true);
        movementGrid.addComponentColumn(this::movementProofCell).setHeader("Bukti").setWidth("90px");
        movementGrid.addComponentColumn(this::movementActionsCell).setHeader("Aksi").setWidth("90px");
        movementGrid.setHeight("310px");
    }

    private Div movementTimeCell(StockMovement movement) {
        Div cell = new Div();
        cell.addClassName("movement-time");
        Span date = new Span(movement.createdAt().format(MOVEMENT_FORMAT));
        date.addClassName("movement-date");
        cell.add(date);
        return cell;
    }

    private Div movementTypeCell(StockMovement movement) {
        Div cell = new Div();
        cell.addClassName("movement-type");
        if (movement.type() == null) {
            cell.add(UiKit.badge("-", "neutral"));
        } else if (movement.type().name().equals("IN")) {
            cell.add(UiKit.badge("Masuk", "safe"));
        } else {
            cell.add(UiKit.badge("Keluar", "critical"));
        }
        return cell;
    }

    private Span movementQuantityCell(StockMovement movement) {
        String sign = movement.type() != null && movement.type().name().equals("IN") ? "+" : "-";
        Span quantity = new Span(sign + movement.quantity());
        quantity.addClassName("movement-quantity");
        quantity.addClassName(sign.equals("+") ? "positive" : "negative");
        return quantity;
    }

    private Div movementProofCell(StockMovement movement) {
        Div cell = new Div();
        cell.addClassName("image-cell");
        if (movement.proofPath() == null) {
            Span empty = new Span("-");
            empty.addClassName("muted-text");
            cell.add(empty);
            return cell;
        }
        Image image = new Image(ViewSupport.imageUrl(movement.proofPath()), "Bukti pergerakan");
        image.addClassName("grid-thumb");
        Button preview = new Button(image,
                event -> new ImagePreviewDialog("Bukti " + movement.medicineName(),
                        ViewSupport.imageUrl(movement.proofPath())).open());
        preview.addClassName("thumb-button");
        preview.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        cell.add(preview);
        return cell;
    }

    private Div movementActionsCell(StockMovement movement) {
        Div cell = new Div();
        cell.addClassName("row-actions");
        User user = AuthSession.currentUser().orElse(null);
        if (user == null || !user.isAdmin()) {
            Span empty = new Span("-");
            empty.addClassName("muted-text");
            cell.add(empty);
            return cell;
        }
        Button delete = new Button(UiKit.icon(VaadinIcon.TRASH, null),
                event -> confirmDeleteMovement(movement));
        delete.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        delete.addClassName("icon-button");
        delete.getElement().setProperty("title", "Batalkan pergerakan");
        cell.add(delete);
        return cell;
    }

    private void confirmDeleteMovement(StockMovement movement) {
        Dialog dialog = new Dialog();
        dialog.addClassName("app-dialog");
        dialog.setHeaderTitle("Hapus pergerakan?");
        dialog.add(new Span("Pergerakan " + movement.type().name() + " " + movement.quantity()
                + " " + movement.medicineName() + " akan dibatalkan dan stok disesuaikan."));
        Button cancel = new Button("Batal", event -> dialog.close());
        Button confirm = new Button("Hapus", event -> {
            try {
                User user = AuthSession.currentUser().orElse(null);
                movementUseCase.delete(movement.id(), user);
                ViewSupport.success("Pergerakan berhasil dihapus");
                dialog.close();
                refresh();
            } catch (DomainException exception) {
                ViewSupport.error(exception.getMessage());
            }
        });
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private void confirmDelete(Medicine medicine) {
        Dialog dialog = new Dialog();
        dialog.addClassName("app-dialog");
        dialog.setHeaderTitle("Hapus obat?");
        dialog.add(new Span("Obat \"" + medicine.name() + "\" dan riwayat pergerakannya akan dihapus."));
        Button cancel = new Button("Batal", event -> dialog.close());
        Button confirm = new Button("Hapus", event -> {
            try {
                medicineUseCase.delete(medicine.id());
                ViewSupport.success("Obat berhasil dihapus");
                dialog.close();
                refresh();
            } catch (DomainException exception) {
                ViewSupport.error(exception.getMessage());
            }
        });
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private void openAiDialog() {
        User user = AuthSession.currentUser().orElse(null);
        if (user == null || !user.isAdmin()) {
            ViewSupport.error("Hanya admin yang boleh memakai AI Copilot");
            return;
        }
        new AiProcurementDialog(aiUseCase, aiExecutor, this::refresh).open();
    }

    private void focusCriticalStock() {
        search.clear();
        categoryFilter.setValue(ALL_CATEGORIES);
        sortSelect.setValue(MedicineSort.STOCK);
        refresh();
    }

    private void updateInsight(List<Medicine> inventory) {
        LocalDate today = LocalDate.now();
        List<Medicine> low = inventory.stream().filter(Medicine::isLowStock).toList();
        List<Medicine> expiringSoon = inventory.stream()
                .filter(medicine -> isExpiringSoon(medicine, today)).toList();
        List<Medicine> empty = inventory.stream().filter(medicine -> medicine.stock() == 0).toList();

        if (inventory.isEmpty()) {
            insightHeadline.setText("Belum ada data obat untuk dianalisis");
            insightDetail.setText("Tambahkan obat pertama Anda, lalu AI akan mulai memantau stok kritis.");
            return;
        }
        if (low.isEmpty() && expiringSoon.isEmpty()) {
            insightHeadline.setText("Inventaris dalam kondisi sehat ✨");
            insightDetail.setText("AI tidak menemukan stok kritis atau obat yang mendekati kedaluwarsa. "
                    + "Tetap pantau pergerakan stok secara berkala.");
            return;
        }
        StringBuilder detail = new StringBuilder();
        if (!empty.isEmpty()) {
            detail.append(empty.size()).append(" obat habis");
        }
        if (!low.isEmpty()) {
            if (detail.length() > 0) {
                detail.append(" • ");
            }
            detail.append(low.size()).append(" di bawah stok minimum");
        }
        if (!expiringSoon.isEmpty()) {
            if (detail.length() > 0) {
                detail.append(" • ");
            }
            detail.append(expiringSoon.size()).append(" mendekati kedaluwarsa");
        }
        detail.append(". Prioritaskan: ");
        List<Medicine> priority = priorityMedicines(inventory);
        detail.append(priority.stream().limit(3).map(Medicine::name)
                .reduce((left, right) -> left + ", " + right).orElse("—"));
        insightHeadline.setText("AI menemukan " + (low.size() + expiringSoon.size())
                + " hal yang perlu perhatian");
        insightDetail.setText(detail.toString());
    }

    private void updatePriority(List<Medicine> inventory) {
        priorityList.removeAll();
        List<Medicine> priority = priorityMedicines(inventory);
        if (priority.isEmpty()) {
            Div empty = new Div();
            empty.addClassName("priority-empty");
            Div iconWrap = new Div(UiKit.icon(VaadinIcon.CHECK_CIRCLE, "priority-empty-icon"));
            iconWrap.addClassName("priority-empty-icon-wrap");
            Span title = new Span("Semua stok aman");
            title.addClassName("priority-empty-title");
            Span copy = new Span("Tidak ada obat yang perlu direstock saat ini.");
            copy.addClassName("priority-empty-text");
            empty.add(iconWrap, title, copy);
            priorityList.add(empty);
            return;
        }
        User user = AuthSession.currentUser().orElse(null);
        boolean canRestock = user != null;
        priority.stream().limit(5).forEach(medicine -> priorityList.add(priorityItem(medicine, canRestock)));
    }

    private Div priorityItem(Medicine medicine, boolean canRestock) {
        Div item = new Div();
        item.addClassName("priority-item");
        Div top = new Div();
        top.addClassName("priority-item-top");
        Span name = new Span(medicine.name());
        name.addClassName("priority-name");
        top.add(name, priorityBadge(medicine));
        Span meta = new Span("Stok " + medicine.stock() + " " + medicine.unit()
                + " • minimum " + medicine.minStock());
        meta.addClassName("priority-meta");
        item.add(top, meta);
        if (canRestock) {
            Button restock = new Button("Restock", UiKit.icon(VaadinIcon.PLUS, "button-icon"),
                    event -> new MovementDialog(medicine, medicineUseCase, movementUseCase,
                            fileStorage, this::refresh).open());
            restock.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            restock.addClassName("priority-action");
            item.add(restock);
        }
        return item;
    }

    private Span priorityBadge(Medicine medicine) {
        if (medicine.stock() == 0) {
            return UiKit.badge("Habis", "critical");
        }
        if (medicine.isLowStock()) {
            return UiKit.badge("Menipis", "low");
        }
        return UiKit.badge("Expired dekat", "low");
    }

    private List<Medicine> priorityMedicines(List<Medicine> inventory) {
        LocalDate today = LocalDate.now();
        return inventory.stream()
                .filter(medicine -> medicine.isLowStock() || isExpiringSoon(medicine, today))
                .sorted(Comparator.comparingInt(Medicine::stock)
                        .thenComparing(Medicine::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private boolean isExpiringSoon(Medicine medicine, LocalDate today) {
        return medicine.expiryDate() != null
                && !medicine.expiryDate().isAfter(today.plusDays(EXPIRY_WINDOW_DAYS));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteGuard.requireLogin(event)) {
            return;
        }
        User user = AuthSession.currentUser().orElse(null);
        boolean admin = user != null && user.isAdmin();
        adminOnlyButtons.forEach(button -> button.setVisible(admin));
        refresh();
    }

    private void refresh() {
        if (refreshing) {
            return;
        }
        User user = AuthSession.currentUser().orElse(null);
        if (user == null) {
            return;
        }
        refreshing = true;
        try {
            String selected = categoryFilter.getValue();
            String category = selected == null || ALL_CATEGORIES.equals(selected) ? null : selected;
            DashboardData data = presenter.load(search.getValue(), category, sortSelect.getValue());
            InventorySummary summary = data.summary();
            totalTypes.setValue(summary.totalTypes());
            totalUnits.setValue(summary.totalUnits());
            lowStock.setValue(summary.lowStockCount());
            expiring.setValue(summary.expiringSoonCount());
            totalUnits.setHint(summary.totalUnits() + " unit tersedia");
            lowStock.setHint(summary.lowStockCount() == 0 ? "Semua stok aman" : "Butuh perhatian hari ini");
            expiring.setHint(summary.expiringSoonCount() == 0 ? "Tidak ada risiko" : "Dalam 30 hari ke depan");

            List<String> categories = new ArrayList<>();
            categories.add(ALL_CATEGORIES);
            categories.addAll(data.categories());
            categoryFilter.setItems(categories);
            categoryFilter.setValue(categories.contains(selected) ? selected : ALL_CATEGORIES);

            medicineGrid.setItems(data.medicines());
            movementGrid.setItems(movementUseCase.findByUser(user.id()));

            List<Medicine> inventory = medicineUseCase.search(null, null, MedicineSort.STOCK);
            updateInsight(inventory);
            updatePriority(inventory);
        } finally {
            refreshing = false;
        }
    }

    private static final class StatCard extends Div {

        private final Span value = new Span("0");
        private final Span hint = new Span();

        private StatCard(String label, VaadinIcon symbol, String tone, String hintText) {
            addClassName("stat-card");
            addClassName("tone-" + tone);
            Div iconWrap = new Div(UiKit.icon(symbol, "stat-icon"));
            iconWrap.addClassName("stat-icon-wrap");
            Span labelSpan = new Span(label);
            labelSpan.addClassName("stat-label");
            value.addClassName("stat-value");
            hint.addClassName("stat-hint");
            hint.setText(hintText);
            Div body = new Div(labelSpan, value, hint);
            body.addClassName("stat-body");
            add(iconWrap, body);
        }

        private void setValue(int number) {
            value.setText(String.valueOf(number));
        }

        private void setHint(String text) {
            hint.setText(text);
        }
    }
}
