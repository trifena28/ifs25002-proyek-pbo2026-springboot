package org.delcom.ifs25002springbootmonitoringp3k.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MovementType;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.StockMovement;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.User;
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.RouteGuard;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.UserUseCase;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Route(value = "user-movements", layout = MainLayout.class)
public class UserMovementsView extends VerticalLayout implements BeforeEnterObserver {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID"));

    private final UserUseCase userUseCase;
    private final Select<User> userSelect = new Select<>();
    private final Grid<StockMovement> grid = new Grid<>(StockMovement.class, false);
    private final Span total = new Span("0");
    private final Span totalIn = new Span("0");
    private final Span totalOut = new Span("0");
    private List<User> users = List.of();

    public UserMovementsView(UserUseCase userUseCase) {
        this.userUseCase = userUseCase;
        addClassName("dashboard-page");
        setPadding(false);
        setSpacing(false);

        add(UiKit.pageHeader("ADMINISTRATOR", "Pergerakan User",
                "Lihat riwayat stok milik user lain dalam mode read-only.",
                summaryPill(VaadinIcon.LIST, "Transaksi", total, "blue"),
                summaryPill(VaadinIcon.ARROW_DOWN, "Masuk", totalIn, "green"),
                summaryPill(VaadinIcon.ARROW_UP, "Keluar", totalOut, "rose")));

        Div card = new Div();
        card.addClassName("section-card");
        card.addClassName("table-card");

        Div head = new Div();
        head.addClassName("section-card-head");
        head.add(UiKit.sectionHeading("Riwayat Read-only",
                "Pilih user untuk melihat seluruh pergerakan stoknya."));

        userSelect.setLabel("Pilih user");
        userSelect.setWidth("340px");
        userSelect.addClassName("toolbar-field");
        userSelect.setItemLabelGenerator(user -> user.fullName() + " (@" + user.username() + ")");
        userSelect.addValueChangeListener(event -> loadMovements(event.getValue()));
        head.add(userSelect);
        card.add(head);

        grid.addClassName("movement-grid");
        grid.addComponentColumn(this::timeCell).setHeader("Waktu").setWidth("175px");
        grid.addColumn(StockMovement::medicineName).setHeader("Obat").setAutoWidth(true);
        grid.addComponentColumn(this::typeCell).setHeader("Tipe").setWidth("115px");
        grid.addComponentColumn(this::quantityCell).setHeader("Jumlah").setWidth("95px");
        grid.addColumn(movement -> movement.note() == null ? "-" : movement.note())
                .setHeader("Catatan").setAutoWidth(true);
        grid.addComponentColumn(this::proofCell).setHeader("Bukti").setWidth("90px");
        grid.setHeight("430px");
        card.add(grid);

        add(card);
    }

    private Div summaryPill(VaadinIcon symbol, String label, Span value, String tone) {
        Div pill = new Div();
        pill.addClassName("header-stat");
        pill.addClassName("tone-" + tone);
        Div iconWrap = new Div(UiKit.icon(symbol, "header-stat-icon"));
        iconWrap.addClassName("header-stat-icon-wrap");
        Div copy = new Div();
        copy.addClassName("header-stat-copy");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("header-stat-label");
        value.addClassName("header-stat-value");
        copy.add(labelSpan, value);
        pill.add(iconWrap, copy);
        return pill;
    }

    private Div timeCell(StockMovement movement) {
        Div cell = new Div();
        cell.addClassName("movement-time");
        Span date = new Span(movement.createdAt().format(FORMAT));
        date.addClassName("movement-date");
        cell.add(date);
        return cell;
    }

    private Span typeCell(StockMovement movement) {
        if (movement.type() == MovementType.IN) {
            return UiKit.badge("Masuk", "safe");
        }
        return UiKit.badge("Keluar", "critical");
    }

    private Span quantityCell(StockMovement movement) {
        boolean incoming = movement.type() == MovementType.IN;
        Span quantity = new Span((incoming ? "+" : "-") + movement.quantity());
        quantity.addClassName("movement-quantity");
        quantity.addClassName(incoming ? "positive" : "negative");
        return quantity;
    }

    private Div proofCell(StockMovement movement) {
        Div cell = new Div();
        cell.addClassName("image-cell");
        if (movement.proofPath() == null) {
            Span empty = new Span("-");
            empty.addClassName("muted-text");
            cell.add(empty);
            return cell;
        }
        Image image = new Image(ViewSupport.imageUrl(movement.proofPath()), "Bukti");
        image.addClassName("grid-thumb");
        Button preview = new Button(image,
                event -> new ImagePreviewDialog("Bukti " + movement.medicineName(),
                        ViewSupport.imageUrl(movement.proofPath())).open());
        preview.addClassName("thumb-button");
        preview.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        cell.add(preview);
        return cell;
    }

    private void loadMovements(User user) {
        if (user == null) {
            grid.setItems(List.of());
            total.setText("0");
            totalIn.setText("0");
            totalOut.setText("0");
            return;
        }
        List<StockMovement> movements = userUseCase.movementsForUser(user.id());
        grid.setItems(movements);
        total.setText(String.valueOf(movements.size()));
        totalIn.setText(String.valueOf(movements.stream()
                .filter(movement -> movement.type() == MovementType.IN).count()));
        totalOut.setText(String.valueOf(movements.stream()
                .filter(movement -> movement.type() == MovementType.OUT).count()));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteGuard.requireAdmin(event)) {
            return;
        }
        users = userUseCase.listUsers();
        userSelect.setItems(users);

        Optional<String> rawId = event.getLocation().getQueryParameters().getSingleParameter("userId");
        User selected = users.isEmpty() ? null : users.getFirst();
        if (rawId.isPresent()) {
            try {
                int id = Integer.parseInt(rawId.get());
                selected = users.stream().filter(user -> user.id() == id).findFirst().orElse(selected);
            } catch (NumberFormatException ignored) {
                selected = users.isEmpty() ? null : users.getFirst();
            }
        }
        userSelect.setValue(selected);
        loadMovements(selected);
    }
}
