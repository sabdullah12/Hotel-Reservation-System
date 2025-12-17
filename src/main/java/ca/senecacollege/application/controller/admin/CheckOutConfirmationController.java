package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.Node;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CheckOutConfirmationController {

    private static final Logger LOG = LoggerUtil.getLogger(CheckOutConfirmationController.class);

    @FXML
    void onExitClick(ActionEvent event) {
        LOG.info("Checkout confirmation: Exit → Reservation Search");
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/ca/senecacollege/view/admin/reservation-search.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Hotel Kiosk System");
            stage.show();
            LOG.info("Loaded scene: /ca/senecacollege/view/admin/reservation-search.fxml");
        } catch (IOException e) {
            LoggerUtil.logException("CheckOutConfirmationController.onExitClick(load reservation-search.fxml)", e);
            LOG.log(Level.SEVERE, "Failed to load reservation-search.fxml", e);
        }
    }
}
