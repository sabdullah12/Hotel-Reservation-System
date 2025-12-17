
package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.model.ReservationWithGuest;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class BillingController {

    private static final Logger LOG = LoggerUtil.getLogger(BillingController.class);

    @FXML
    private Label reservationSummaryLabel;

    private static final double SINGLE_ROOM_PRICE = 150.0;
    private static final double DOUBLE_ROOM_PRICE = 250.0;
    private static final double DELUXE_ROOM_PRICE = 350.0;
    private static final double PENTHOUSE_PRICE   = 500.0;
    private static final double TAX_RATE          = 0.13;

    @FXML
    public void initialize() {
        LOG.info("BillingController initialized → populating billing summary.");
        populateBillingSummary();
    }

    private void populateBillingSummary() {
        ReservationWithGuest sel = SessionData.getSelectedReservation();
        if (sel == null) {
            LOG.warning("No reservation selected for billing.");
            reservationSummaryLabel.setText("No reservation selected.");
            return;
        }

        int single = sel.getSingleRooms();
        int dbl    = sel.getDoubleRooms();
        int deluxe = sel.getDeluxeRooms();
        int pent   = sel.getPenthouseRooms();

        LocalDate in  = sel.getCheckInDate();
        LocalDate out = sel.getCheckOutDate();

        long nights = (in != null && out != null) ? ChronoUnit.DAYS.between(in, out) : 1;
        if (nights < 1) nights = 1;

        double nightlySum = (single * SINGLE_ROOM_PRICE)
                + (dbl    * DOUBLE_ROOM_PRICE)
                + (deluxe * DELUXE_ROOM_PRICE)
                + (pent   * PENTHOUSE_PRICE);

        double subtotal = nightlySum * nights;
        double tax      = subtotal * TAX_RATE;
        double total    = subtotal + tax;


        String logMsg = String.format(
                "Billing computed for guestId=%s resId=%s: nights=%d (in=%s, out=%s), " +
                        "rooms[s=%d,d=%d,dx=%d,p=%d], subtotal=%.2f, tax=%.2f, total=%.2f",
                nz(sel.getGuestId()),
                String.valueOf(sel.getReservationId()),
                nights, fmtDate(in), fmtDate(out),
                single, dbl, deluxe, pent, subtotal, tax, total
        );
        LOG.info(logMsg);

        String format = "%-25s %-25s %-25s%n%n";

        String summary =
                String.format(format,
                        "Guest ID: " + nz(sel.getGuestId()),
                        "CheckInDate: " + fmtDate(in),
                        "CheckOutDate: " + fmtDate(out)) +
                        String.format(format,
                                "NumGuests: " + (sel.getNumberOfGuests() == 0 ? "N/A" : sel.getNumberOfGuests()),
                                "Single Rooms: " + single,
                                "Double Rooms: " + dbl) +
                        String.format(format,
                                "Deluxe Rooms: " + deluxe,
                                "Penthouses: " + pent,
                                "First Name: " + nz(sel.getFirstName())) +
                        String.format(format,
                                "Last Name: " + nz(sel.getLastName()),
                                "Phone Number: " + nz(sel.getPhoneNumber()),
                                "Email: " + nz(sel.getEmail())) +
                        String.format(format,
                                "Country: " + nz(sel.getCountry()),
                                "Province/State: " + nz(sel.getProvince()),
                                "City: " + nz(sel.getCity())) +
                        String.format(format,
                                "Postal Code: " + nz(sel.getPostalCode()),
                                "Status: " + nz(sel.getStatus()),
                                "Amount: $" + String.format("%.2f", subtotal)) +
                        String.format(format,
                                "Discount: $0.00",
                                "Tax: $" + String.format("%.2f", tax),
                                "Total Amount: $" + String.format("%.2f", total));

        reservationSummaryLabel.setText(summary);
    }

    private String fmtDate(LocalDate date) {
        return (date != null) ? date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A";
    }
    private String nz(String s) { return (s == null || s.isBlank()) ? "N/A" : s; }

    @FXML
    private void onGoBackClick(ActionEvent event) {
        LOG.info("Billing: Go Back → Reservation Search");
        loadScene(event, "/ca/senecacollege/view/admin/reservation-search.fxml");
    }

    @FXML
    private void onExitClick(ActionEvent event) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Exit");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("Are you sure you want to exit billing?");

        var result = confirmAlert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            LOG.info("Billing: Exit → Admin Menu");
            loadScene(event, "/ca/senecacollege/view/admin/admin-menu.fxml");
        } else {
            LOG.info("Billing: Exit canceled by user.");
        }
    }


    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Scene scene = new Scene(loader.load());
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(scene);
            stage.show();
            LOG.info("Loaded scene: " + fxmlPath);
        } catch (IOException e) {
            LoggerUtil.logException("BillingController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            Alert a = new Alert(Alert.AlertType.ERROR, "Failed to open the requested screen.");
            a.setHeaderText(null);
            a.setTitle("Navigation Error");
            a.showAndWait();
        }
    }
}
