package ca.senecacollege.application.controller.guest;

import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RoomInformationController {

    private static final Logger LOG = LoggerUtil.getLogger(RoomInformationController.class);

    @FXML
    private Spinner<Integer> singleSpinner;

    @FXML
    private Spinner<Integer> doubleSpinner;

    @FXML
    private Spinner<Integer> deluxeSpinner;

    @FXML
    private Spinner<Integer> penthouseSpinner;

    private Stage stage;
    private Scene scene;

    @FXML
    public void initialize() {
        singleSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 0));
        doubleSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 0));
        deluxeSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 0));
        penthouseSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 0));

        int guests = SessionData.getNumberOfPeople();
        int remaining = guests;

        int doubleRooms = remaining / 4; remaining %= 4;
        int singleRooms = remaining / 2; remaining %= 2;
        if (remaining == 1) singleRooms++;

        doubleSpinner.getValueFactory().setValue(doubleRooms);
        singleSpinner.getValueFactory().setValue(singleRooms);
        deluxeSpinner.getValueFactory().setValue(0);
        penthouseSpinner.getValueFactory().setValue(0);

        LOG.info("Room suggestion based on guests=" + guests + " → doubles=" + doubleRooms + ", singles=" + singleRooms);
    }

    @FXML
    void onContinueClick(ActionEvent event) {
        int single = singleSpinner.getValue();
        int dbl = doubleSpinner.getValue();
        int deluxe = deluxeSpinner.getValue();
        int pent = penthouseSpinner.getValue();

        int totalGuests = SessionData.getNumberOfPeople();
        int guestCapacity = (single * 2) + (dbl * 4) + (deluxe * 2) + (pent * 2);

        if (guestCapacity < totalGuests) {
            LOG.warning("Capacity too low. guests=" + totalGuests + ", capacity=" + guestCapacity);
            showAlert("Room Capacity Too Low",
                    "Selected rooms do not accommodate all guests.\nRequired: " + totalGuests + " | Selected Capacity: " + guestCapacity);
            return;
        }

        if (guestCapacity >= totalGuests + 2) {
            boolean proceed = showConfirmation("Overbooking Notice",
                    "You've selected more rooms than needed.\n\nGuest Count: " + totalGuests +
                            "\nSelected Capacity: " + guestCapacity +
                            "\n\nAre you sure you want to continue?");
            LOG.fine("Overbooking confirmation → " + proceed);
            if (!proceed) return;
        }

        if (totalGuests == 1 && (single + dbl + deluxe + pent) == 0) {
            LOG.warning("No room selected for single-guest booking.");
            showAlert("No Room Selected", "At least one room must be selected.");
            return;
        }

        SessionData.setSingleRoomCount(single);
        SessionData.setDoubleRoomCount(dbl);
        SessionData.setDeluxeRoomCount(deluxe);
        SessionData.setPenthouseCount(pent);
        LOG.info("Saved room counts: single=" + single + ", double=" + dbl + ", deluxe=" + deluxe + ", penthouse=" + pent
                + " → go to guest-information.fxml");

        loadScene(event, "/ca/senecacollege/view/guest-kiosk/guest-information.fxml");
    }

    @FXML
    void onGoBackClick(ActionEvent event) {
        LOG.info("Room info → Back to check-in.fxml");
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/check-in.fxml");
    }

    @FXML
    void onExitClick(ActionEvent event) {
        if (!confirmLeave()) {
            LOG.info("Exit canceled by user (room info).");
            return;
        }

        boolean returnToModify = SessionData.isReturnToModify();
        boolean fromAdmin      = SessionData.isAccessedFromAdmin();

        SessionData.clear();
        LOG.info("SessionData cleared from RoomInformationController.");

        String path = returnToModify
                ? "/ca/senecacollege/view/admin/modify-reservation/reservation-search-modify.fxml"
                : (fromAdmin
                ? "/ca/senecacollege/view/admin/admin-menu.fxml"
                : "/ca/senecacollege/view/main-menu.fxml");

        LOG.info("Exit navigation → " + path);
        try {
            Parent root = FXMLLoader.load(getClass().getResource(path));
            stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            scene = new Scene(root);
            stage.setScene(scene);
            stage.show();
            LOG.info("Loaded scene: " + path);
        } catch (IOException e) {
            LoggerUtil.logException("RoomInformationController.onExitClick(" + path + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + path, e);
            showAlert("Navigation Error", "Could not load: " + path);
        }
    }

    @FXML
    void onRulesClick(ActionEvent event) {
        String rules = """
        • Single Room: Max 2 people
        • Double Room: Max 4 people
        • Deluxe Room: Max 2 people (higher price)
        • Pent House: Max 2 people (higher price)
        • Only 2 adults allowed per room
        • Room combinations must cover all guests
        • At least 1 room must be selected
        • Booking allowed for a single person
        """;
        LOG.info("Rules dialog shown.");
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Room Rules & Regulations");
        alert.setHeaderText("Please review the following:");
        alert.setContentText(rules);
        alert.showAndWait();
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

        boolean result = alert.showAndWait().orElse(stay) == leave;
        LOG.fine("confirmLeave result=" + result + " (editing=" + SessionData.isEditing()
                + ", returnToModify=" + SessionData.isReturnToModify() + ")");
        return result;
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
            LoggerUtil.logException("RoomInformationController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            showAlert("Navigation Error", "Could not load: " + fxmlPath);
        }
    }

    private void showAlert(String title, String msg) {
        LOG.warning("Alert shown: " + title + " - " + msg);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private boolean showConfirmation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        ButtonType yes = new ButtonType("Yes");
        ButtonType no = new ButtonType("No");
        alert.getButtonTypes().setAll(yes, no);

        boolean result = alert.showAndWait().orElse(no) == yes;
        LOG.fine("showConfirmation '" + title + "' → " + result);
        return result;
    }
}
