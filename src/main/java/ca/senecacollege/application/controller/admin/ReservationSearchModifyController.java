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

public class ReservationSearchModifyController {

    private static final Logger LOG = LoggerUtil.getLogger(ReservationSearchModifyController.class);

    @FXML private TableView<ReservationWithGuest> reservationTable;
    @FXML private TableColumn<ReservationWithGuest, String> guestNameColumn;
    @FXML private TableColumn<ReservationWithGuest, String> phoneNumberColumn;
    @FXML private TableColumn<ReservationWithGuest, Number> reservationIdColumn;
    @FXML private TableColumn<ReservationWithGuest, String> statusColumn;

    @FXML private TextField searchField;
    @FXML private Button modifyButton;

    private final ObservableList<ReservationWithGuest> rows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        LOG.info("ReservationSearchModifyController initialized.");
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


        modifyButton.setDisable(true);

        reservationTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel == null) {
                modifyButton.setDisable(true);
                LOG.fine("Selection cleared; modify disabled.");
            } else {
                boolean ok = isModifiable(newSel.getStatus());
                modifyButton.setDisable(!ok);
                LOG.fine("Selected resId=" + newSel.getReservationId() + " status=" + newSel.getStatus()
                        + " → modifiable=" + ok);
            }
        });

        try {
            rows.setAll(ReservationDAO.findAllWithGuest());
            LOG.info("Loaded " + rows.size() + " reservations for modify view.");
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationSearchModifyController.initialize/ReservationDAO.findAllWithGuest", e);
            LOG.log(Level.SEVERE, "Failed to load reservations.", e);
            new Alert(Alert.AlertType.ERROR, "Failed to load reservations from database.").showAndWait();
        }

        showSorted(rows);
    }


    private boolean isModifiable(String statusRaw) {
        if (statusRaw == null) return false;
        String s = statusRaw.trim().toLowerCase();
        return s.equals("booked") || s.equals("checked in");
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
        String q = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();
        LOG.info("Modify search query: '" + q + "'");
        ObservableList<ReservationWithGuest> filtered = rows.filtered(res ->
                (res.getGuestName() != null && res.getGuestName().toLowerCase().contains(q)) ||
                        (res.getPhoneNumber() != null && res.getPhoneNumber().toLowerCase().contains(q)) ||
                        String.valueOf(res.getReservationId()).contains(q) ||
                        (res.getStatus() != null && res.getStatus().toLowerCase().contains(q))
        );
        LOG.fine("Search results: " + filtered.size());
        showSorted(filtered);
    }

    @FXML
    void onResetClick() {
        LOG.info("Modify search reset.");
        searchField.clear();
        showSorted(rows);
    }

    @FXML
    void onModifyClick(ActionEvent event) {
        ReservationWithGuest sel = reservationTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            LOG.info("Modify clicked with no selection.");
            return;
        }

        if (!isModifiable(sel.getStatus())) {
            LOG.info("Attempt to modify non-modifiable resId=" + sel.getReservationId()
                    + " status=" + sel.getStatus());
            showAlert("Not Allowed",
                    "This reservation cannot be modified because it is \"" +
                            (sel.getStatus() == null ? "Unknown" : sel.getStatus()) + "\".\n\n" +
                            "Only reservations with status Booked or Checked In may be modified.");
            return;
        }

        LOG.info("Proceeding to modify flow for resId=" + sel.getReservationId());
        SessionData.beginEdit(sel);
        SessionData.setReturnToModify(true);

        loadScene(event, "/ca/senecacollege/view/guest-kiosk/number-of-people.fxml");
    }

    @FXML
    void onExitClick(ActionEvent event) {
        LOG.info("Exit modify flow → Admin Menu.");
        SessionData.clear();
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
            LoggerUtil.logException("ReservationSearchModifyController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            new Alert(Alert.AlertType.ERROR, "Failed to open the requested screen.").showAndWait();
        }
    }

    private void showAlert(String title, String message) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(message);
        a.showAndWait();
    }
}
