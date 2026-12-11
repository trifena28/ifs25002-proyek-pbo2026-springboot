package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.FileStorage;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.AuthSession;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.StockMovementUseCase;

import java.util.List;

public class MovementDialog extends Dialog {

    private final StockMovementUseCase movementUseCase;
    private final Runnable onSaved;

    private final Select<Medicine> medicine = new Select<>();
    private final Select<MovementType> type = new Select<>();
    private final IntegerField quantity = new IntegerField("Jumlah");
    private final TextArea note = new TextArea("Catatan");
    private final Span stockPreview = new Span();
    private final Upload upload = new Upload();
    private final Span proofName = new Span("Belum ada bukti");
    private String proofPath;

    public MovementDialog(Medicine preselect, MedicineUseCase medicineUseCase,
                          StockMovementUseCase movementUseCase, FileStorage fileStorage, Runnable onSaved) {
        this.movementUseCase = movementUseCase;
        this.onSaved = onSaved;

        addClassName("app-dialog");
        addClassName("form-dialog");
        setHeaderTitle("Catat Pergerakan Stok");
        setWidth("720px");

        add(buildIntro());

        List<Medicine> medicines = medicineUseCase.search(null, null, MedicineSort.NAME);
        medicine.setLabel("Obat");
        medicine.setWidthFull();
        medicine.addClassName("form-field");
        medicine.setItems(medicines);
        medicine.setItemLabelGenerator(item -> item.name() + " (stok " + item.stock() + " " + item.unit() + ")");
        if (preselect != null) {
            medicine.setValue(preselect);
        } else if (!medicines.isEmpty()) {
            medicine.setValue(medicines.getFirst());
        }
        medicine.addValueChangeListener(event -> updateStockPreview());

        type.setLabel("Tipe transaksi");
        type.setItems(MovementType.values());
        type.setItemLabelGenerator(value -> value == MovementType.IN ? "Masuk (IN)" : "Keluar (OUT)");
        type.setValue(MovementType.IN);
        type.setWidthFull();
        type.addClassName("form-field");
        type.addValueChangeListener(event -> updateStockPreview());

        quantity.setMin(1);
        quantity.setValue(1);
        quantity.setWidthFull();
        quantity.addClassName("form-field");
        quantity.addValueChangeListener(event -> updateStockPreview());

        note.setWidthFull();
        note.addClassName("form-field");
        note.setMaxLength(500);
        note.setPlaceholder("Contoh: pembelian bulanan dari apotek kampus");

        Div grid = new Div(medicine, type, quantity, note);
        grid.addClassName("form-grid");
        add(grid);

        stockPreview.addClassName("stock-preview");
        add(stockPreview);

        upload.setUploadHandler(UploadHandler.inMemory((metadata, data) -> {
            try {
                proofPath = fileStorage.store(data, metadata.fileName());
                proofName.setText(metadata.fileName());
            } catch (DomainException exception) {
                ViewSupport.error(exception.getMessage());
            }
        }));
        upload.setAcceptedFileExtensions(".jpg", ".jpeg", ".png", ".webp");
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setMaxFiles(1);
        upload.setDropLabel(new Span("Unggah bukti transaksi (opsional)"));
        upload.addClassName("form-upload");

        Div uploadColumn = new Div();
        uploadColumn.addClassName("form-upload-column");
        Span label = new Span("Bukti transaksi");
        label.addClassName("form-section-label");
        proofName.addClassName("form-upload-name");
        uploadColumn.add(label, upload, proofName);

        Div uploadRow = new Div(uploadColumn);
        uploadRow.addClassName("form-upload-row");
        add(uploadRow);

        Button cancel = new Button("Batal", event -> close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button save = new Button("Simpan Pergerakan", UiKit.icon(VaadinIcon.CHECK, "button-icon"),
                event -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(cancel, save);

        updateStockPreview();
    }

    private Div buildIntro() {
        Div intro = new Div();
        intro.addClassName("dialog-intro");
        Div iconWrap = new Div(UiKit.icon(VaadinIcon.ARROW_UP, "dialog-intro-icon"));
        iconWrap.addClassName("dialog-intro-icon-wrap");
        Div copy = new Div();
        copy.addClassName("dialog-intro-copy");
        Span title = new Span("Catat setiap perubahan stok");
        title.addClassName("dialog-intro-title");
        Span text = new Span("Pergerakan yang tercatat membuat riwayat dan analisis AI tetap akurat.");
        text.addClassName("dialog-intro-text");
        copy.add(title, text);
        intro.add(iconWrap, copy);
        return intro;
    }

    private void updateStockPreview() {
        Medicine selected = medicine.getValue();
        if (selected == null) {
            stockPreview.setVisible(false);
            return;
        }
        int amount = quantity.getValue() == null ? 0 : quantity.getValue();
        boolean incoming = type.getValue() != MovementType.OUT;
        int after = selected.stock() + (incoming ? amount : -amount);
        stockPreview.setVisible(true);
        stockPreview.setText("Stok saat ini " + selected.stock() + " " + selected.unit()
                + " • setelah transaksi " + after + " " + selected.unit());
        stockPreview.removeClassName("is-negative");
        if (after < 0) {
            stockPreview.addClassName("is-negative");
            stockPreview.setText(stockPreview.getText() + " • stok tidak boleh minus");
        }
    }

    private void save() {
        User actor = AuthSession.currentUser().orElse(null);
        if (medicine.getValue() == null || type.getValue() == null || quantity.getValue() == null) {
            ViewSupport.error("Lengkapi obat, tipe, dan jumlah");
            return;
        }
        try {
            movementUseCase.record(medicine.getValue().id(), type.getValue(), quantity.getValue(),
                    note.getValue(), proofPath, actor);
            ViewSupport.success("Pergerakan stok berhasil dicatat");
            close();
            onSaved.run();
        } catch (DomainException exception) {
            ViewSupport.error(exception.getMessage());
        }
    }
}