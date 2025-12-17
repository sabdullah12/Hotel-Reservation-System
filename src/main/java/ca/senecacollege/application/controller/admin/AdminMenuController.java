package ca.senecacollege.application.controller.admin;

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
import javafx.stage.Stage;

import java.io.IOException;
import java.util.logging.Logger;

public class AdminMenuController {

    private static final Logger LOG = LoggerUtil.getLogger(AdminMenuController.class);

    private Stage stage;
    private Scene scene;

    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            scene = new Scene(root);
            stage.setScene(scene);
            stage.show();
            LOG.info(() -> "Loaded scene: " + fxmlPath);
        } catch (IOException e) {
            LoggerUtil.logException("AdminMenuController.loadScene(" + fxmlPath + ")", e);
            LOG.severe("Failed to load FXML: " + fxmlPath);

            Alert a = new Alert(Alert.AlertType.ERROR, "Failed to open the requested screen.");
            a.setHeaderText(null);
            a.setTitle("Navigation Error");
            a.showAndWait();
        }
    }

    @FXML
    void onSearchReservationClick(ActionEvent event) {
        LOG.info("Admin selected: Search Reservation");
        loadScene(event, "/ca/senecacollege/view/admin/reservation-search.fxml");
    }

    @FXML
    void onAddReservationClick(ActionEvent event) {
        SessionData.clear();
        LOG.info("Admin selected: Add Reservation (launch kiosk flow)");
        SessionData.setAccessedFromAdmin(true);
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/number-of-people.fxml");
    }


    @FXML
    void onModifyReservationClick(ActionEvent event) {
        LOG.info("Admin selected: Modify Reservation");
        loadScene(event, "/ca/senecacollege/view/admin/modify-reservation/reservation-search-modify.fxml");
    }

    @FXML
    void onCancelReservationClick(ActionEvent event) {
        LOG.info("Admin selected: Cancel Reservation");
        loadScene(event, "/ca/senecacollege/view/admin/cancel-reservation/reservation-search-cancel.fxml");
    }

    @FXML
    void onExitClick(ActionEvent event) {
        LOG.info("Admin chose: Logout (confirmation shown)");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Logout");
        alert.setHeaderText(null);
        alert.setContentText("Are you sure you want to log out?");

        if (alert.showAndWait().filter(response -> response == ButtonType.OK).isPresent()) {
            LOG.info("Admin confirmed logout → Main Menu");
            loadScene(event, "/ca/senecacollege/view/main-menu.fxml");
        } else {
            LOG.info("Admin canceled logout");
        }
    }
}
