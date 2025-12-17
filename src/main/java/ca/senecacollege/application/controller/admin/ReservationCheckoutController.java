package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.database.BillingDAO;
import ca.senecacollege.application.database.ReservationDAO;
import ca.senecacollege.application.model.ReservationWithGuest;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReservationCheckoutController {

    private static final Logger LOG = LoggerUtil.getLogger(ReservationCheckoutController.class);

    @FXML private Label reservationSummaryLabel;

    private static final double SINGLE_ROOM_PRICE = 150.0;
    private static final double DOUBLE_ROOM_PRICE = 250.0;
    private static final double DELUXE_ROOM_PRICE = 350.0;
    private static final double PENTHOUSE_PRICE   = 500.0;
    private static final double TAX_RATE          = 0.13;

    private double subtotalBeforeDiscount;
    private double discountPct;
    private double discountAmount;
    private double taxableSubtotal;
    private double taxAmount;
    private double totalAmount;

    @FXML
    public void initialize() {
        LOG.info("ReservationCheckoutController initialized → populating summary.");
        populateSummary();
    }

    private void populateSummary() {
        ReservationWithGuest sel = SessionData.getSelectedReservation();
        if (sel == null) {
            LOG.warning("No reservation selected for checkout.");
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

        subtotalBeforeDiscount = (single * SINGLE_ROOM_PRICE +
                dbl    * DOUBLE_ROOM_PRICE +
                deluxe * DELUXE_ROOM_PRICE +
                pent   * PENTHOUSE_PRICE) * nights;

        discountPct     = SessionData.getCheckoutDiscountPct();
        discountAmount  = subtotalBeforeDiscount * (discountPct / 100.0);
        taxableSubtotal = subtotalBeforeDiscount - discountAmount;
        taxAmount       = taxableSubtotal * TAX_RATE;
        totalAmount     = taxableSubtotal + taxAmount;

        LOG.info(String.format(
                "Checkout summary for resId=%s guestId=%s: nights=%d, rooms[s=%d,d=%d,dx=%d,p=%d], subtotal=%.2f, discount=%.2f (%.2f%%), tax=%.2f, total=%.2f",
                String.valueOf(sel.getReservationId()), nz(sel.getGuestId()), nights,
                single, dbl, deluxe, pent,
                subtotalBeforeDiscount, discountAmount, discountPct, taxAmount, totalAmount
        ));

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
                                "Amount: $" + fmt(subtotalBeforeDiscount)) +
                        String.format(format,
                                "Discount: " + fmt(discountPct) + "%",
                                "Tax: $" + fmt(taxAmount),
                                "Total Amount: $" + fmt(totalAmount));

        reservationSummaryLabel.setText(summary);
    }

    private String fmtDate(LocalDate d) {
        return d == null ? "N/A" : d.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
    private String nz(String s) { return (s == null || s.isBlank()) ? "N/A" : s; }
    private String fmt(double v) { return String.format("%.2f", v); }

    @FXML
    void onCheckOutClick(ActionEvent event) {
        ReservationWithGuest sel = SessionData.getSelectedReservation();
        if (sel != null) {
            LOG.info("Initiating checkout for reservationId=" + sel.getReservationId());
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Confirm Check-Out");
            confirmAlert.setHeaderText(null);
            confirmAlert.setContentText("Are you sure you want to check out guest: " + sel.getGuestName() + "?");
            var result = confirmAlert.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                LOG.info("Checkout canceled by admin.");
                return;
            }
            sel.statusProperty().set("Checked Out");
            try {
                ReservationDAO.updateStatus(sel.getReservationId(), "Checked Out");
                LOG.info("Updated reservation status to 'Checked Out' for resId=" + sel.getReservationId());
            } catch (SQLException e) {
                LoggerUtil.logException("ReservationCheckoutController.onCheckOutClick/ReservationDAO.updateStatus", e);
                LOG.log(Level.SEVERE, "Failed to update reservation status.", e);
            }
            try {
                int billId = BillingDAO.insert(sel.getReservationId(),
                        taxableSubtotal,
                        taxAmount,
                        totalAmount,
                        discountAmount);
                LOG.info("Inserted billing record for resId=" + sel.getReservationId() + " billId=" + billId);
            } catch (SQLException e) {
                LoggerUtil.logException("ReservationCheckoutController.onCheckOutClick/BillingDAO.insert", e);
                LOG.log(Level.SEVERE, "Failed to insert billing record.", e);
            }
            go(event, "/ca/senecacollege/view/admin/checking-out-guest/check-out-confirmation.fxml");
        } else {
            LOG.warning("Checkout attempted with no reservation selected.");
        }
    }

    @FXML
    void onGoBackClick(ActionEvent event) {
        LOG.info("Checkout → Back to discount prompt.");
        go(event, "/ca/senecacollege/view/admin/checking-out-guest/discount-prompt.fxml");
    }

    @FXML
    void onExitClick(ActionEvent event) {
        LOG.info("Checkout → Exit to reservation search.");
        go(event, "/ca/senecacollege/view/admin/reservation-search.fxml");
    }

    private void go(ActionEvent e, String fxml) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxml));
            Stage stage = (Stage) ((Node) e.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Hotel Kiosk System");
            stage.show();
            LOG.info("Loaded scene: " + fxml);
        } catch (IOException ex) {
            LoggerUtil.logException("ReservationCheckoutController.go(" + fxml + ")", ex);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxml, ex);
        }
    }
}
