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
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class NumberOfPeopleController {

    private static final Logger LOG = LoggerUtil.getLogger(NumberOfPeopleController.class);

    @FXML
    private TextField numberOfPeopleField;

    @FXML
    public void initialize() {
        int existing = SessionData.getNumberOfPeople();
        if (existing > 0) {
            numberOfPeopleField.setText(String.valueOf(existing));
            LOG.info("Prefilled number of people: " + existing);
        } else {
            LOG.info("No prefilled number of people.");
        }
    }

    @FXML
    void onContinueClick(ActionEvent event) {
        String input = numberOfPeopleField.getText() == null ? "" : numberOfPeopleField.getText().trim();

        if (!input.matches("\\d+") || Integer.parseInt(input) <= 0) {
            LOG.warning("Invalid number-of-people input: '" + input + "'");
            showAlert("Invalid Input", "Please enter a valid positive number.");
            return;
        }

        int people = Integer.parseInt(input);
        SessionData.setNumberOfPeople(people);
        LOG.info("Number of people set to " + people + " → navigating to check-in.fxml");
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/check-in.fxml");
    }

    @FXML
    void onGoBackClick(ActionEvent event) {
        if (!confirmLeave("Go Back")) {
            LOG.info("Go Back canceled by user.");
            return;
        }

        String target;
        if (SessionData.isEditing()) {
            target = "/ca/senecacollege/view/admin/modify-reservation/reservation-search-modify.fxml";
            LOG.info("Returning to modify search (editing flow).");

        } else if (SessionData.isAccessedFromAdmin()) {
            target = "/ca/senecacollege/view/admin/admin-menu.fxml";
            LOG.info("Back to Admin Menu from new booking; clearing SessionData.");
            SessionData.clear();
        } else {
            target = "/ca/senecacollege/view/main-menu.fxml";
            LOG.info("Back to Main Menu (kiosk flow); clearing SessionData.");
            SessionData.clear();
        }

        loadScene(event, target);
    }

    @FXML
    void onExitClick(ActionEvent event) {
        if (!confirmLeave("Exit")) {
            LOG.info("Exit canceled by user.");
            return;
        }

        boolean fromAdmin = SessionData.isAccessedFromAdmin();
        SessionData.clear();
        LOG.info("SessionData cleared on Exit. Navigating to " + (fromAdmin ? "Admin Menu" : "Main Menu"));

        loadScene(event, fromAdmin
                ? "/ca/senecacollege/view/admin/admin-menu.fxml"
                : "/ca/senecacollege/view/main-menu.fxml");
    }


    private boolean confirmLeave(String actionLabel) {
        boolean leavingModifyFlow = SessionData.isEditing() || SessionData.isReturnToModify();
        String msg = leavingModifyFlow
                ? "Are you sure you want to leave? Any changes you've made will not be saved."
                : "Are you sure you want to leave? Any data you've entered will be cleared.";

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm " + (actionLabel == null ? "Leave" : actionLabel));
        alert.setHeaderText(null);
        alert.setContentText(msg);

        ButtonType leave = new ButtonType("Leave");
        ButtonType stay  = new ButtonType("Stay");
        alert.getButtonTypes().setAll(leave, stay);

        boolean result = alert.showAndWait().orElse(stay) == leave;
        LOG.fine("confirmLeave(" + actionLabel + ") → " + result +
                " (editing=" + SessionData.isEditing() + ", returnToModify=" + SessionData.isReturnToModify() + ")");
        return result;
    }

    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
            LOG.info("Loaded scene: " + fxmlPath);
        } catch (IOException e) {
            LoggerUtil.logException("NumberOfPeopleController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            showAlert("Navigation Error", "Could not load: " + fxmlPath);
        }
    }

    private void showAlert(String title, String message) {
        LOG.warning("Alert shown: " + title + " - " + message);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
