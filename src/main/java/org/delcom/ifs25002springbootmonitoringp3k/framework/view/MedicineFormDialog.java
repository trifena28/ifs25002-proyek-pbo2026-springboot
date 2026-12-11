package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineDraft;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.FileStorage;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;

import java.util.ArrayList;
import java.util.List;

public class MedicineFormDialog extends Dialog {

    private final MedicineUseCase medicineUseCase;
    private final Runnable onSaved;
    private final Medicine existing;

    private final TextField name = new TextField("Nama obat");
    private final ComboBox<String> category = new ComboBox<>("Jenis / kategori obat");
    private final ComboBox<String> unit = new ComboBox<>("Satuan");
    private final IntegerField stock = new IntegerField("Stok");
    private final IntegerField minStock = new IntegerField("Stok minimum");
    private final DatePicker expiryDate = new DatePicker("Kedaluwarsa");
    private final Upload upload = new Upload();
    private final Span uploadName = new Span("Belum ada gambar");
    private final Image preview = new Image();
    private String imagePath;

    public MedicineFormDialog(Medicine existing, MedicineUseCase medicineUseCase,
                              FileStorage fileStorage, Runnable onSaved) {
        this.existing = existing;
        this.medicineUseCase = medicineUseCase;
        this.onSaved = onSaved;
        this.imagePath = existing == null ? null : existing.imagePath();

        addClassName("app-dialog");
        addClassName("form-dialog");
        setHeaderTitle(existing == null ? "Tambah Obat Baru" : "Edit Data Obat");
        setWidth("760px");

        add(buildIntro());

        name.setRequiredIndicatorVisible(true);
        category.setRequiredIndicatorVisible(true);
        unit.setRequiredIndicatorVisible(true);
        name.setWidthFull();
        category.setWidthFull();
        unit.setWidthFull();
        name.addClassName("form-field");
        category.addClassName("form-field");
        unit.addClassName("form-field");
        category.setAllowCustomValue(true);
        category.setItems(medicineUseCase.categories());
        category.setHelperText("Pilih jenis yang sudah ada atau ketik jenis obat baru.");
        unit.setAllowCustomValue(true);
        unit.setItems(unitSuggestions());
        unit.setHelperText("Pilih satuan yang ada atau ketik satuan baru.");
        stock.setMin(0);
        minStock.setMin(0);
        stock.setValue(0);
        minStock.setValue(0);
        stock.setWidthFull();
        minStock.setWidthFull();
        stock.addClassName("form-field");
        minStock.addClassName("form-field");
        expiryDate.setWidthFull();
        expiryDate.addClassName("form-field");
        expiryDate.setHelperText("Kosongkan bila obat tidak memiliki tanggal kedaluwarsa.");

        Div grid = new Div(name, category, unit, stock, minStock, expiryDate);
        grid.addClassName("form-grid");
        add(grid);

        upload.setUploadHandler(UploadHandler.inMemory((metadata, data) -> {
            try {
                imagePath = fileStorage.store(data, metadata.fileName());
                uploadName.setText(metadata.fileName());
                showPreview(ViewSupport.imageUrl(imagePath));
            } catch (DomainException exception) {
                ViewSupport.error(exception.getMessage());
            }
        }));
        upload.setAcceptedFileExtensions(".jpg", ".jpeg", ".png", ".webp");
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setMaxFiles(1);
        upload.setDropLabel(new Span("Tarik gambar ke sini atau klik untuk memilih"));
        upload.addClassName("form-upload");

        preview.addClassName("form-image-preview");
        preview.setVisible(false);

        Div uploadColumn = new Div();
        uploadColumn.addClassName("form-upload-column");
        Span label = new Span("Foto obat");
        label.addClassName("form-section-label");
        uploadName.addClassName("form-upload-name");
        uploadColumn.add(label, upload, uploadName);

        Div uploadRow = new Div(preview, uploadColumn);
        uploadRow.addClassName("form-upload-row");
        add(uploadRow);

        if (existing != null) {
            name.setValue(existing.name());
            category.setValue(existing.category());
            unit.setValue(existing.unit());
            stock.setValue(existing.stock());
            minStock.setValue(existing.minStock());
            expiryDate.setValue(existing.expiryDate());
            if (existing.imagePath() != null) {
                uploadName.setText("Gambar tersimpan");
                showPreview(ViewSupport.imageUrl(existing.imagePath()));
            }
        }

        Button cancel = new Button("Batal", event -> close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button save = new Button("Simpan Obat", UiKit.icon(VaadinIcon.CHECK, "button-icon"),
                event -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(cancel, save);
    }

    private Div buildIntro() {
        Div intro = new Div();
        intro.addClassName("dialog-intro");
        Div iconWrap = new Div(UiKit.icon(VaadinIcon.PACKAGE, "dialog-intro-icon"));
        iconWrap.addClassName("dialog-intro-icon-wrap");
        Div copy = new Div();
        copy.addClassName("dialog-intro-copy");
        Span title = new Span(existing == null ? "Lengkapi katalog P3K" : "Perbarui data obat");
        title.addClassName("dialog-intro-title");
        Span text = new Span("Data yang rapi membuat AI lebih akurat saat menyusun rekomendasi pengadaan.");
        text.addClassName("dialog-intro-text");
        copy.add(title, text);
        intro.add(iconWrap, copy);
        return intro;
    }

    private void showPreview(String url) {
        preview.setSrc(url);
        preview.setVisible(true);
    }

    private List<String> unitSuggestions() {
        List<String> units = new ArrayList<>(medicineUseCase.units());
        for (String common : List.of("tablet", "kapsul", "strip", "botol", "sachet", "tube",
                "pak", "pcs", "ampul", "tetes")) {
            if (!units.contains(common)) {
                units.add(common);
            }
        }
        return units;
    }

    private void save() {
        MedicineDraft draft = new MedicineDraft(
                name.getValue(),
                category.getValue(),
                unit.getValue(),
                stock.getValue() == null ? 0 : stock.getValue(),
                minStock.getValue() == null ? 0 : minStock.getValue(),
                expiryDate.getValue(),
                imagePath);
        try {
            if (existing == null) {
                medicineUseCase.create(draft);
                ViewSupport.success("Obat berhasil ditambahkan");
            } else {
                medicineUseCase.update(existing.id(), draft);
                ViewSupport.success("Obat berhasil diperbarui");
            }
            close();
            onSaved.run();
        } catch (DomainException exception) {
            ViewSupport.error(exception.getMessage());
        }
    }
}