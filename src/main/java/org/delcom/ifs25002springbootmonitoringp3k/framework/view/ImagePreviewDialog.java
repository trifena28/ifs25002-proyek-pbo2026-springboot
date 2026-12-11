package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;

/**
 * Modal zoom gambar: 1.0x sampai 1.8x, bisa lewat tombol maupun preset.
 */
public class ImagePreviewDialog extends Dialog {

    private static final double MIN_ZOOM = 1.0;
    private static final double MAX_ZOOM = 1.8;
    private static final double STEP = 0.2;
    private static final int BASE_WIDTH = 320;

    private final Image image;
    private final Span zoomLabel = new Span();
    private double zoom = 1.0;

    public ImagePreviewDialog(Medicine medicine) {
        this(medicine.name(), ViewSupport.imageUrl(medicine.imagePath()));
    }

    public ImagePreviewDialog(String title, String imageUrl) {
        addClassName("app-dialog");
        addClassName("image-dialog");
        setHeaderTitle(title);
        setWidth("760px");

        image = new Image(imageUrl, title);
        image.addClassName("image-zoom-target");

        Div stage = new Div(image);
        stage.addClassName("image-zoom-container");

        Button zoomOut = new Button("−", event -> setZoom(zoom - STEP));
        Button zoomIn = new Button("+", event -> setZoom(zoom + STEP));
        zoomOut.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        zoomIn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        zoomOut.addClassName("zoom-button");
        zoomIn.addClassName("zoom-button");

        zoomLabel.addClassName("zoom-label");

        Div controls = new Div(zoomOut, zoomLabel, zoomIn);
        controls.addClassName("zoom-controls");

        Div presets = new Div();
        presets.addClassName("zoom-presets");
        for (double value = MIN_ZOOM; value <= MAX_ZOOM + 0.01; value += STEP) {
            double preset = Math.round(value * 10.0) / 10.0;
            Button button = new Button(String.format("%.1fx", preset), event -> setZoom(preset));
            button.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            button.addClassName("zoom-preset");
            presets.add(button);
        }

        Div hint = new Div(UiKit.icon(VaadinIcon.INFO_CIRCLE, "hint-icon"));
        hint.addClassName("zoom-hint");
        hint.add(new Span("Gunakan tombol + / − atau pilih preset zoom (1.0x – 1.8x)."));

        Button close = new Button("Tutup", event -> close());
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(close);

        add(stage, controls, presets, hint);
        applyZoom();
    }

    private void setZoom(double value) {
        if (value < MIN_ZOOM || value > MAX_ZOOM) {
            return;
        }
        zoom = Math.round(value * 10.0) / 10.0;
        applyZoom();
    }

    private void applyZoom() {
        image.setWidth((int) (BASE_WIDTH * zoom) + "px");
        zoomLabel.setText(String.format("%.1fx", zoom));
    }
}
