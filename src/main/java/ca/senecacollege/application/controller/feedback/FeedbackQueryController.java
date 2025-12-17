package ca.senecacollege.application.controller.feedback;

import ca.senecacollege.application.database.ReservationDAO;
import ca.senecacollege.application.model.ReservationWithGuest;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FeedbackQueryController {

    private static final Logger LOG = LoggerUtil.getLogger(FeedbackQueryController.class);

    @FXML private TextField phoneField;
    @FXML private TableView<ReservationWithGuest> table;
    @FXML private TableColumn<ReservationWithGuest, String> nameCol;
    @FXML private TableColumn<ReservationWithGuest, String> phoneCol;
    @FXML private Button selectButton;

    private final ObservableList<ReservationWithGuest> rows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        LOG.info("FeedbackQueryController initialized.");
        nameCol.setCellValueFactory(cd -> cd.getValue().guestNameProperty());
        phoneCol.setCellValueFactory(cd -> cd.getValue().phoneNumberProperty());


        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        nameCol.setStyle("-fx-alignment: CENTER;");
        phoneCol.setStyle("-fx-alignment: CENTER;");
        table.setPlaceholder(new Label("No results"));


        selectButton.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            boolean eligible = n != null && n.getStatus() != null &&
                    n.getStatus().equalsIgnoreCase("Checked Out");
            selectButton.setDisable(!eligible);
            if (n != null) {
                LOG.fine("Row selected: resId=" + n.getReservationId()
                        + " status=" + n.getStatus() + " → eligible=" + eligible);
            }
        });


        table.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(ReservationWithGuest item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setStyle(""); setDisable(false); return; }
                boolean eligible = item.getStatus() != null &&
                        item.getStatus().equalsIgnoreCase("Checked Out");
                setStyle(eligible ? "" : "-fx-opacity: 0.6;");
            }
        });


        try {
            rows.setAll(ReservationDAO.findAllWithGuest());
            LOG.info("Loaded " + rows.size() + " reservations for feedback query.");
        } catch (SQLException e) {
            LoggerUtil.logException("FeedbackQueryController.initialize/ReservationDAO.findAllWithGuest", e);
            LOG.log(Level.SEVERE, "Failed to load reservations.", e);
        }


        rows.addAll(SessionData.getConfirmedReservations());
        SessionData.getConfirmedReservations().addListener((ListChangeListener<ReservationWithGuest>) c -> {
            while (c.next()) {
                if (c.wasAdded())   rows.addAll(c.getAddedSubList());
                if (c.wasRemoved()) rows.removeAll(c.getRemoved());
            }
            LOG.fine("Session reservations merged; total now " + rows.size());
            showAll();
        });

        showAll();
    }

    private void showAll() {
        table.setItems(rows.sorted((a, b) ->
                a.getGuestName().compareToIgnoreCase(b.getGuestName())));
    }

    @FXML
    void onPhoneEnter(javafx.scene.input.KeyEvent e) {
        if (e.getCode() == KeyCode.ENTER) doSearch();
    }

    @FXML
    void onSearchClick(ActionEvent e) { doSearch(); }

    private void doSearch() {
        String q = phoneField.getText() == null ? "" : phoneField.getText().trim().toLowerCase();
        LOG.info("Feedback query search: '" + q + "'");
        if (q.isEmpty()) { showAll(); return; }

        String[] tokens = q.split("\\s+");
        ObservableList<ReservationWithGuest> filtered = rows.filtered(r -> {
            String name  = safe(r.getGuestName());
            String phone = safe(r.getPhoneNumber());

            boolean nameMatches = true;
            for (String t : tokens) {
                if (!name.contains(t)) { nameMatches = false; break; }
            }
            boolean phoneMatches = phone.contains(q);
            return nameMatches || phoneMatches;
        });

        LOG.fine("Search results: " + filtered.size());
        table.setItems(filtered.sorted((a, b) ->
                a.getGuestName().compareToIgnoreCase(b.getGuestName())));
    }

    private String safe(String s) { return s == null ? "" : s.toLowerCase(); }

    @FXML
    void onResetClick(ActionEvent e) {
        LOG.info("Feedback query reset.");
        phoneField.clear();
        showAll();
    }

    @FXML
    void onSelectClick(ActionEvent e) {
        ReservationWithGuest sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            LOG.info("Select clicked with no row selected.");
            return;
        }

        if (sel.getStatus() == null || !sel.getStatus().equalsIgnoreCase("Checked Out")) {
            LOG.info("Selection not eligible for feedback: resId=" + sel.getReservationId()
                    + " status=" + sel.getStatus());
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Not Eligible");
            a.setHeaderText("Feedback is only available after checkout.");
            a.setContentText("Please select a reservation with status \"Checked Out\".");
            a.showAndWait();
            return;
        }

        LOG.info("Proceeding to feedback form for resId=" + sel.getReservationId());
        SessionData.setSelectedReservation(sel);
        loadScene(e, "/ca/senecacollege/view/feedback/feedback.fxml");
    }

    @FXML
    void onCancelClick(ActionEvent e) {
        LOG.info("Feedback query → back to main menu.");
        loadScene(e, "/ca/senecacollege/view/main-menu.fxml");
    }

    private void loadScene(ActionEvent e, String fxml) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxml));
            Stage stage = (Stage) ((Node) e.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Hotel Kiosk System");
            stage.show();
            LOG.info("Loaded scene: " + fxml);
        } catch (IOException ex) {
            LoggerUtil.logException("FeedbackQueryController.loadScene(" + fxml + ")", ex);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxml, ex);
            new Alert(Alert.AlertType.ERROR, "Failed to open the requested screen.").showAndWait();
        }
    }
}
