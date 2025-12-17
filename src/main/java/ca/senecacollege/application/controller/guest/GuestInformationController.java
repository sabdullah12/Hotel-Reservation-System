package ca.senecacollege.application.controller.guest;

import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GuestInformationController {

    private static final Logger LOG = LoggerUtil.getLogger(GuestInformationController.class);

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField middleNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField cityField;
    @FXML private TextField provinceField;
    @FXML private TextField countryField;
    @FXML private TextField addressField;
    @FXML private TextField postalCodeField;

    private Stage stage;
    private Scene scene;

    @FXML
    public void initialize() {
        firstNameField.setText(nullSafe(SessionData.getGuestFirstName()));
        middleNameField.setText(nullSafe(SessionData.getGuestMiddleName()));
        lastNameField.setText(nullSafe(SessionData.getGuestLastName()));
        emailField.setText(nullSafe(SessionData.getEmail()));
        phoneField.setText(nullSafe(SessionData.getPhoneNumber()));
        cityField.setText(nullSafe(SessionData.getCity()));
        provinceField.setText(nullSafe(SessionData.getProvince()));
        countryField.setText(nullSafe(SessionData.getCountry()));
        addressField.setText(nullSafe(SessionData.getAddress()));
        postalCodeField.setText(nullSafe(SessionData.getPostalCode()));
        LOG.info("GuestInformationController initialized with any existing SessionData values.");
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }

    @FXML
    void onContinueClick(ActionEvent event) {
        if (!validateFields()) {
            LOG.warning("Guest info validation failed; staying on page.");
            return;
        }


        SessionData.setGuestFirstName(firstNameField.getText().trim());
        SessionData.setGuestMiddleName(middleNameField.getText().trim());
        SessionData.setGuestLastName(lastNameField.getText().trim());
        SessionData.setEmail(emailField.getText().trim());
        SessionData.setPhoneNumber(phoneField.getText().trim());
        SessionData.setCity(cityField.getText().trim());
        SessionData.setProvince(provinceField.getText().trim());
        SessionData.setCountry(countryField.getText().trim());
        SessionData.setAddress(addressField.getText().trim());
        SessionData.setPostalCode(postalCodeField.getText().trim());

        LOG.info("Guest information saved to SessionData. Navigating to reservation.fxml");
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/reservation.fxml");
    }

    @FXML
    void onGoBackClick(ActionEvent event) {
        LOG.info("Guest info → Back to room-information.fxml");
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/room-information.fxml");
    }

    @FXML
    void onExitClick(ActionEvent event) {
        if (!confirmLeave()) {
            LOG.info("Guest info exit canceled by user.");
            return;
        }

        boolean returnToModify = SessionData.isReturnToModify();
        boolean fromAdmin      = SessionData.isAccessedFromAdmin();

        SessionData.clear();
        LOG.info("SessionData cleared from GuestInformationController.");

        String path = returnToModify
                ? "/ca/senecacollege/view/admin/modify-reservation/reservation-search-modify.fxml"
                : (fromAdmin
                ? "/ca/senecacollege/view/admin/admin-menu.fxml"
                : "/ca/senecacollege/view/main-menu.fxml");

        LOG.info("Guest info exit → " + path);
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
            LoggerUtil.logException("GuestInformationController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            showError("Navigation Error", "Could not load: " + fxmlPath);
        }
    }

    private boolean validateFields() {
        if (firstNameField.getText().isBlank() || lastNameField.getText().isBlank()
                || emailField.getText().isBlank() || phoneField.getText().isBlank()
                || cityField.getText().isBlank() || provinceField.getText().isBlank()
                || countryField.getText().isBlank() || addressField.getText().isBlank()
                || postalCodeField.getText().isBlank()) {
            showError("Missing Fields", "Please fill out all required fields (Middle Name is optional).");
            return false;
        }

        if (!emailField.getText().matches("^[\\w.-]+@[\\w.-]+\\.[A-Za-z]{2,}$")) {
            showError("Invalid Email", "Please enter a valid email address.");
            return false;
        }

        if (!phoneField.getText().matches("\\d{10}")) {
            showError("Invalid Phone Number", "Phone number must be 10 digits.");
            return false;
        }

        if (!postalCodeField.getText().matches("^[A-Za-z0-9 ]+$")) {
            showError("Invalid Postal Code", "Postal code format is incorrect.");
            return false;
        }

        return true;
    }

    private void showError(String title, String message) {
        LOG.warning("Validation error: " + title + " - " + message);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
