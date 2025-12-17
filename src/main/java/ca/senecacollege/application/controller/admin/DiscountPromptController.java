
package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DiscountPromptController {

    private static final Logger LOG = LoggerUtil.getLogger(DiscountPromptController.class);

    @FXML private TextField discountField;

    @FXML
    public void initialize() {
        double pct = SessionData.getCheckoutDiscountPct();
        if (pct > 0) {
            discountField.setText(String.valueOf(pct));
            LOG.info("Pre-filled discount percentage: " + pct);
        } else {
            LOG.info("No pre-existing discount; input empty.");
        }
    }

    @FXML
    void onSubmit(ActionEvent e) {
        String raw = discountField.getText();
        double pct = 0.0;

        if (raw != null && !raw.isBlank()) {
            try {
                pct = Double.parseDouble(raw.trim());
                if (pct < 0 || pct > 100) {
                    LOG.warning("Invalid discount value entered: " + raw);
                    warn("Invalid Discount", "Please enter a percentage between 0 and 100.");
                    return;
                }
            } catch (NumberFormatException ex) {
                LoggerUtil.logException("DiscountPromptController.onSubmit/parseDouble", ex);
                warn("Invalid Discount", "Please enter a numeric discount percentage.");
                return;
            }
        }

        SessionData.setCheckoutDiscountPct(pct);
        LOG.info("Discount set to " + pct + "%. Navigating to reservation checkout.");
        go(e, "/ca/senecacollege/view/admin/checking-out-guest/reservation-checkout.fxml");
    }

    @FXML
    void onCancel(ActionEvent e) {
        LOG.info("Discount entry canceled. Returning to reservation search.");

        go(e, "/ca/senecacollege/view/admin/reservation-search.fxml");
    }


    private void go(ActionEvent e, String fxml) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxml));
            Stage stage = (Stage)((Node)e.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Hotel Kiosk System");
            stage.show();
            LOG.info("Loaded scene: " + fxml);
        } catch (IOException ex) {
            LoggerUtil.logException("DiscountPromptController.go(" + fxml + ")", ex);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxml, ex);
            alert("Navigation Error", "Could not load: " + fxml);
        }
    }

    private void alert(String header, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle("Error"); a.setHeaderText(header); a.setContentText(msg);
        a.showAndWait();
    }
    private void warn(String header, String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle("Warning"); a.setHeaderText(header); a.setContentText(msg);
        a.showAndWait();
    }
}
