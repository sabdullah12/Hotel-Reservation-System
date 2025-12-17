package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.database.ReservationDAO;
import ca.senecacollege.application.model.ReservationWithGuest;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReservationSearchCancelController {

    private static final Logger LOG = LoggerUtil.getLogger(ReservationSearchCancelController.class);

    @FXML private TableView<ReservationWithGuest> reservationTable;
    @FXML private TableColumn<ReservationWithGuest, String> guestNameColumn;
    @FXML private TableColumn<ReservationWithGuest, String> phoneNumberColumn;
    @FXML private TableColumn<ReservationWithGuest, Number> reservationIdColumn;
    @FXML private TableColumn<ReservationWithGuest, String> statusColumn;

    @FXML private TextField searchField;
    @FXML private Button cancelButton;

    private final ObservableList<ReservationWithGuest> rows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        LOG.info("ReservationSearchCancelController initialized.");
        guestNameColumn.setCellValueFactory(cd -> cd.getValue().guestNameProperty());
        phoneNumberColumn.setCellValueFactory(cd -> cd.getValue().phoneNumberProperty());
        reservationIdColumn.setCellValueFactory(cd -> cd.getValue().reservationIdProperty());
        statusColumn.setCellValueFactory(cd -> cd.getValue().statusProperty());

        reservationTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        guestNameColumn.setStyle("-fx-alignment: CENTER-LEFT;");
        phoneNumberColumn.setStyle("-fx-alignment: CENTER;");
        reservationIdColumn.setStyle("-fx-alignment: CENTER;");
        statusColumn.setStyle("-fx-alignment: CENTER;");
        reservationTable.setPlaceholder(new Label("No results"));

        cancelButton.setDisable(true);

        reservationTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n == null) {
                cancelButton.setDisable(true);
                LOG.fine("Selection cleared; cancel disabled.");
                return;
            }
            String status = (n.getStatus() == null ? "" : n.getStatus()).toLowerCase();
            boolean canCancel = status.equals("booked");
            cancelButton.setDisable(!canCancel);
            LOG.fine("Selected resId=" + n.getReservationId() + " status=" + status + " → cancelEnabled=" + canCancel);
        });

        refreshFromDb();
    }

    private void refreshFromDb() {
        try {
            rows.setAll(ReservationDAO.findAllWithGuest());
            LOG.info("Loaded " + rows.size() + " reservations for cancel view.");
            showSorted(rows);
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationSearchCancelController.refreshFromDb/ReservationDAO.findAllWithGuest", e);
            LOG.log(Level.SEVERE, "Failed loading reservations.", e);
            reservationTable.setItems(FXCollections.observableArrayList());
            new Alert(Alert.AlertType.ERROR, "Failed to load reservations from database.").showAndWait();
        }
    }

    private void showSorted(ObservableList<ReservationWithGuest> list) {
        reservationTable.setItems(list.sorted((a, b) ->
                a.getGuestName().compareToIgnoreCase(b.getGuestName())));
    }

    @FXML
    void onSearchClick(ActionEvent e) { doSearch(); }

    @FXML
    void onSearchKeyPress(javafx.scene.input.KeyEvent e) {
        if (e.getCode() == javafx.scene.input.KeyCode.ENTER) doSearch();
    }

    private void doSearch() {
        String q = (searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim());
        LOG.info("Cancel search query: '" + q + "'");
        ObservableList<ReservationWithGuest> filtered = rows.filtered(res -> {
            String name   = (res.getGuestName()   == null ? "" : res.getGuestName()).toLowerCase();
            String phone  = (res.getPhoneNumber() == null ? "" : res.getPhoneNumber()).toLowerCase();
            String status = (res.getStatus()      == null ? "" : res.getStatus()).toLowerCase();
            String rid    = String.valueOf(res.getReservationId());
            return name.contains(q) || phone.contains(q) || rid.contains(q) || status.contains(q);
        });
        LOG.fine("Search results: " + filtered.size());
        showSorted(filtered);
    }

    @FXML
    void onResetClick() {
        LOG.info("Cancel search reset.");
        searchField.clear();
        refreshFromDb();
    }

    @FXML
    void onCancelClick(ActionEvent event) {
        ReservationWithGuest sel = reservationTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            LOG.info("Cancel clicked with no selection.");
            return;
        }

        String status = (sel.getStatus() == null ? "" : sel.getStatus()).toLowerCase();
        if (!status.equals("booked")) {
            LOG.info("Attempt to cancel non-booked reservationId=" + sel.getReservationId() + " (status=" + status + ")");
            new Alert(Alert.AlertType.INFORMATION,
                    "Only bookings with status 'Booked' can be cancelled.")
                    .showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Cancellation");
        confirm.setHeaderText("Are you sure you want to cancel this booking?");
        confirm.setContentText("Guest: " + sel.getGuestName() +
                "\nReservation ID: " + sel.getReservationId() +
                "\nStatus: " + sel.getStatus());

        ButtonType yesBtn = new ButtonType("Yes", ButtonBar.ButtonData.OK_DONE);
        ButtonType noBtn = new ButtonType("No", ButtonBar.ButtonData.CANCEL_CLOSE);
        confirm.getButtonTypes().setAll(yesBtn, noBtn);

        confirm.showAndWait().ifPresent(response -> {
            if (response == yesBtn) {
                LOG.info("Confirmed cancellation for reservationId=" + sel.getReservationId());

                sel.statusProperty().set("Cancelled");


                try {
                    ReservationDAO.updateStatus(sel.getReservationId(), "Cancelled");
                    LOG.info("Updated DB status to 'Cancelled' for resId=" + sel.getReservationId());
                } catch (SQLException e) {
                    LoggerUtil.logException("ReservationSearchCancelController.onCancelClick/ReservationDAO.updateStatus", e);
                    LOG.log(Level.SEVERE, "Failed to update status to 'Cancelled' for resId=" + sel.getReservationId(), e);
                    new Alert(Alert.AlertType.ERROR, "Failed to update reservation status.").showAndWait();
                    refreshFromDb();
                    return;
                }


                SessionData.setSelectedReservation(sel);

                loadScene(event, "/ca/senecacollege/view/admin/cancel-reservation/reservation-cancel-confirmation.fxml");
            } else {
                LOG.info("Cancellation dialog dismissed (No).");
            }
        });
    }

    @FXML
    void onExitClick(ActionEvent event) {
        LOG.info("Exit cancel flow → Admin Menu.");
        loadScene(event, "/ca/senecacollege/view/admin/admin-menu.fxml");
    }

    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Hotel Kiosk System");
            stage.show();
            LOG.info("Loaded scene: " + fxmlPath);
        } catch (IOException e) {
            LoggerUtil.logException("ReservationSearchCancelController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            new Alert(Alert.AlertType.ERROR, "Failed to open the requested screen.").showAndWait();
        }
    }
}
