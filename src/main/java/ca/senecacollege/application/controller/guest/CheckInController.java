package ca.senecacollege.application.controller.guest;

import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CheckInController {

    private static final Logger LOG = LoggerUtil.getLogger(CheckInController.class);

    @FXML
    private DatePicker checkInDatePicker;

    @FXML
    private DatePicker checkOutDatePicker;

    private Stage stage;
    private Scene scene;

    @FXML
    public void initialize() {
        if (SessionData.getCheckInDate() != null) {
            checkInDatePicker.setValue(SessionData.getCheckInDate());
        }
        if (SessionData.getCheckOutDate() != null) {
            checkOutDatePicker.setValue(SessionData.getCheckOutDate());
        }
        LOG.info("CheckInController initialized. Prefill: in="
                + SessionData.getCheckInDate() + ", out=" + SessionData.getCheckOutDate());
    }

    @FXML
    void onContinueClick(ActionEvent event) {
        LocalDate checkIn  = checkInDatePicker.getValue();
        LocalDate checkOut = checkOutDatePicker.getValue();
        LocalDate today    = LocalDate.now();

        if (checkIn == null || checkOut == null) {
            LOG.warning("Continue blocked: missing date(s). in=" + checkIn + ", out=" + checkOut);
            showAlert("Missing Date", "Please select both check-in and check-out dates.");
            return;
        }

        if (checkIn.isBefore(today)) {
            LOG.warning("Invalid check-in date: " + checkIn + " < today=" + today);
            showAlert("Invalid Check-In", "Check-in date cannot be in the past.");
            return;
        }

        if (!checkOut.isAfter(checkIn)) {
            LOG.warning("Invalid check-out date: out=" + checkOut + " not after in=" + checkIn);
            showAlert("Invalid Check-Out", "Check-out date must be after check-in date.");
            return;
        }

        SessionData.setCheckInDate(checkIn);
        SessionData.setCheckOutDate(checkOut);
        LOG.info("Dates set. in=" + checkIn + ", out=" + checkOut + " → go to room-information.fxml");

        loadScene(event, "/ca/senecacollege/view/guest-kiosk/room-information.fxml");
    }

    @FXML
    void onGoBackClick(ActionEvent event) {
        LOG.info("Back to number-of-people.fxml");
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/number-of-people.fxml");
    }

    @FXML
    void onExitClick(ActionEvent event) {
        if (!confirmLeave()) {
            LOG.info("Exit canceled by user.");
            return;
        }

        boolean returnToModify = SessionData.isReturnToModify();
        boolean fromAdmin      = SessionData.isAccessedFromAdmin();

        SessionData.clear();
        LOG.info("SessionData cleared from CheckInController.");

        String path = returnToModify
                ? "/ca/senecacollege/view/admin/modify-reservation/reservation-search-modify.fxml"
                : (fromAdmin
                ? "/ca/senecacollege/view/admin/admin-menu.fxml"
                : "/ca/senecacollege/view/main-menu.fxml");

        LOG.info("Exit navigation → " + path);
        loadScene(event, path);
    }

    private boolean confirmLeave() {
        boolean leavingModifyFlow = SessionData.isEditing() || SessionData.isReturnToModify();
        String msg = leavingModifyFlow
                ? "Are you sure you want to leave? Any changes you've made will not be saved."
                : "Are you sure you want to leave? Any data you've entered will be cleared.";

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Exit");
        alert.setHeaderText(null);
        alert.setContentText(msg);

        ButtonType leave = new ButtonType("Leave");
        ButtonType stay  = new ButtonType("Stay");
        alert.getButtonTypes().setAll(leave, stay);

        boolean willLeave = alert.showAndWait().orElse(stay) == leave;
        LOG.fine("confirmLeave result=" + willLeave + " (editing=" + SessionData.isEditing()
                + ", returnToModify=" + SessionData.isReturnToModify() + ")");
        return willLeave;
    }

    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            scene = new Scene(root);
            stage.setScene(scene);
            stage.show();
            LOG.info("Loaded scene: " + fxmlPath);
        } catch (IOException e) {
            LoggerUtil.logException("CheckInController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            showAlert("Navigation Error", "Could not load: " + fxmlPath);
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
