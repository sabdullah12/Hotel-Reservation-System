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

public class ReservationSearchController {

    private static final Logger LOG = LoggerUtil.getLogger(ReservationSearchController.class);

    @FXML private TableView<ReservationWithGuest> reservationTable;
    @FXML private TableColumn<ReservationWithGuest, String> guestNameColumn;
    @FXML private TableColumn<ReservationWithGuest, String> phoneNumberColumn;
    @FXML private TableColumn<ReservationWithGuest, Number> reservationIdColumn;
    @FXML private TableColumn<ReservationWithGuest, String> statusColumn;

    @FXML private TextField searchField;
    @FXML private Button checkInButton;
    @FXML private Button checkOutButton;
    @FXML private Button billingButton;

    private final ObservableList<ReservationWithGuest> reservations = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        LOG.info("ReservationSearchController initialized.");
        guestNameColumn.setCellValueFactory(cd -> cd.getValue().guestNameProperty());
        phoneNumberColumn.setCellValueFactory(cd -> cd.getValue().phoneNumberProperty());
        reservationIdColumn.setCellValueFactory(cd -> cd.getValue().reservationIdProperty());
        statusColumn.setCellValueFactory(cd -> cd.getValue().statusProperty());

        reservationTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);


        guestNameColumn.setStyle("-fx-alignment: CENTER;");
        phoneNumberColumn.setStyle("-fx-alignment: CENTER;");
        reservationIdColumn.setStyle("-fx-alignment: CENTER;");
        statusColumn.setStyle("-fx-alignment: CENTER;");

        reservationTable.setPlaceholder(new Label("No results"));


        checkInButton.setDisable(true);
        checkOutButton.setDisable(true);
        billingButton.setDisable(true);


        reservationTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel == null) {
                checkInButton.setDisable(true);
                checkOutButton.setDisable(true);
                billingButton.setDisable(true);
                LOG.fine("Selection cleared; action buttons disabled.");
            } else {
                String status = (newSel.getStatus() == null ? "" : newSel.getStatus()).toLowerCase();
                boolean canCheckIn  = status.equals("booked");
                boolean canCheckOut = status.equals("checked in");
                checkInButton.setDisable(!canCheckIn);
                checkOutButton.setDisable(!canCheckOut);
                billingButton.setDisable(false);
                LOG.fine("Selected resId=" + newSel.getReservationId() + " status=" + status +
                        " → checkIn=" + canCheckIn + ", checkOut=" + canCheckOut + ", billing=true");
            }
        });

        refreshFromDb();
    }

    private void refreshFromDb() {
        try {
            reservations.setAll(ReservationDAO.findAllWithGuest());
            LOG.info("Loaded " + reservations.size() + " reservations for admin search.");
            sortAndShow();
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationSearchController.refreshFromDb/ReservationDAO.findAllWithGuest", e);
            LOG.log(Level.SEVERE, "Failed to load reservations.", e);
            reservationTable.setItems(FXCollections.observableArrayList());
            new Alert(Alert.AlertType.ERROR, "Failed to load reservations from database.").showAndWait();
        }
    }

    private void sortAndShow() {
        reservationTable.setItems(reservations.sorted((a, b) ->
                a.getGuestName().compareToIgnoreCase(b.getGuestName())));
    }

    @FXML
    void onResetClick() {
        LOG.info("Search reset → reload from DB.");
        searchField.clear();
        refreshFromDb();
    }

    @FXML
    void onSearchKeyPress(javafx.scene.input.KeyEvent event) {
        if (event.getCode() == javafx.scene.input.KeyCode.ENTER) doSearch();
    }

    @FXML
    void onSearchClick(ActionEvent e) { doSearch(); }

    private void doSearch() {
        String q = (searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim());
        LOG.info("Search query: '" + q + "'");
        ObservableList<ReservationWithGuest> filtered = reservations.filtered(res -> {
            String name   = (res.getGuestName()   == null ? "" : res.getGuestName()).toLowerCase();
            String phone  = (res.getPhoneNumber() == null ? "" : res.getPhoneNumber()).toLowerCase();
            String status = (res.getStatus()      == null ? "" : res.getStatus()).toLowerCase();
            String rid    = String.valueOf(res.getReservationId());
            return name.contains(q) || phone.contains(q) || rid.contains(q) || status.contains(q);
        });
        LOG.fine("Search results: " + filtered.size());
        reservationTable.setItems(filtered.sorted((a, b) ->
                a.getGuestName().compareToIgnoreCase(b.getGuestName())));
    }

    @FXML
    void onCheckOutClick(ActionEvent event) {
        ReservationWithGuest sel = reservationTable.getSelectionModel().getSelectedItem();
        if (sel != null) {
            LOG.info("Proceed to checkout for resId=" + sel.getReservationId());
            SessionData.setSelectedReservation(sel);
            loadScene(event, "/ca/senecacollege/view/admin/checking-out-guest/discount-prompt.fxml");
        } else {
            LOG.info("Checkout clicked with no selection.");
        }
    }

    @FXML
    void onCheckInClick(ActionEvent event) {
        var selected = reservationTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            LOG.info("Attempting check-in for resId=" + selected.getReservationId());

            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Confirm Check-In");
            confirmAlert.setHeaderText(null);
            confirmAlert.setContentText("Are you sure you want to check in guest: " + selected.getGuestName() + "?");

            var result = confirmAlert.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                LOG.info("Check-in canceled by admin.");
                return;
            }

            selected.statusProperty().set("Checked In");
            try {
                ReservationDAO.updateStatus(selected.getReservationId(), "Checked In");
                LOG.info("Updated DB status to 'Checked In' for resId=" + selected.getReservationId());
            } catch (SQLException e) {
                LoggerUtil.logException("ReservationSearchController.onCheckInClick/ReservationDAO.updateStatus", e);
                LOG.log(Level.SEVERE, "Failed to update status to 'Checked In' for resId=" + selected.getReservationId(), e);
                new Alert(Alert.AlertType.ERROR, "Failed to update reservation status.").showAndWait();
            }

            refreshFromDb();
            SessionData.setSelectedReservation(selected);
            loadScene(event, "/ca/senecacollege/view/admin/checking-in-guest/check-in-confirmation.fxml");
        } else {
            LOG.info("Check-in clicked with no selection.");
        }
    }

    @FXML
    void onBillingClick(ActionEvent event) {
        var selected = reservationTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            LOG.info("Billing view for resId=" + selected.getReservationId());
            SessionData.setSelectedReservation(selected);
            loadScene(event, "/ca/senecacollege/view/admin/billing.fxml");
        } else {
            LOG.info("Billing clicked with no selection.");
        }
    }

    @FXML
    void onExitClick(ActionEvent event) {
        LOG.info("Exit admin search → Admin Menu.");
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
            LoggerUtil.logException("ReservationSearchController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            new Alert(Alert.AlertType.ERROR, "Failed to open the requested screen.").showAndWait();
        }
    }
}
