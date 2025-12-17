package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.stage.Stage;

import java.util.logging.Level;
import java.util.logging.Logger;

public class ReservationCancelConfirmationController {

    private static final Logger LOG = LoggerUtil.getLogger(ReservationCancelConfirmationController.class);

    public void onExitClick(ActionEvent event) {
        LOG.info("Reservation cancellation confirmed. Returning to reservation-search-cancel.fxml.");
        loadScene(event, "/ca/senecacollege/view/admin/cancel-reservation/reservation-search-cancel.fxml");
    }

    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Hotel Kiosk System");
            stage.show();
            LOG.info("Loaded scene: " + fxmlPath);
        } catch (Exception e) {
            LoggerUtil.logException("ReservationCancelConfirmationController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
        }
    }
}
