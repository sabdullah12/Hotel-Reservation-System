package ca.senecacollege.application.controller.guest;

import ca.senecacollege.application.database.GuestDAO;
import ca.senecacollege.application.database.ReservationDAO;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.Node;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReservationController implements Initializable {

    private static final Logger LOG = LoggerUtil.getLogger(ReservationController.class);

    @FXML private Label reservationSummaryLabel;

    private static final double SINGLE_ROOM_PRICE = 150.0;
    private static final double DOUBLE_ROOM_PRICE = 250.0;
    private static final double DELUXE_ROOM_PRICE = 350.0;
    private static final double PENTHOUSE_PRICE   = 500.0;
    private static final double TAX_RATE          = 0.13;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        LOG.info("ReservationController initialized → populating summary.");
        populateSummary();
    }

    private void populateSummary() {
        int single = SessionData.getSingleRoomCount();
        int dbl    = SessionData.getDoubleRoomCount();
        int deluxe = SessionData.getDeluxeRoomCount();
        int pent   = SessionData.getPenthouseCount();

        var in  = SessionData.getCheckInDate();
        var out = SessionData.getCheckOutDate();
        long nights = (in != null && out != null) ? ChronoUnit.DAYS.between(in, out) : 1;
        if (nights < 1) nights = 1;

        double subtotal = (single * SINGLE_ROOM_PRICE +
                dbl    * DOUBLE_ROOM_PRICE +
                deluxe * DELUXE_ROOM_PRICE +
                pent   * PENTHOUSE_PRICE) * nights;

        double tax = subtotal * TAX_RATE;
        double total = subtotal + tax;

        LOG.info(String.format(
                "Summary: nights=%d, rooms[s=%d,d=%d,dx=%d,p=%d], subtotal=%.2f, tax=%.2f, total=%.2f",
                nights, single, dbl, deluxe, pent, subtotal, tax, total));

        String format = "%-25s %-25s %-25s%n%n";

        String summary = String.format(format,
                "Guest ID: " + SessionData.getGuestId(),
                "CheckInDate: " + formatDate(in),
                "CheckOutDate: " + formatDate(out)) +

                String.format(format,
                        "NumGuests: " + SessionData.getNumberOfPeople(),
                        "Single Rooms: " + single,
                        "Double Rooms: " + dbl) +

                String.format(format,
                        "Deluxe Rooms: " + deluxe,
                        "Penthouses: " + pent,
                        "First Name: " + pad(SessionData.getGuestFirstName())) +

                String.format(format,
                        "Last Name: " + pad(SessionData.getGuestLastName()),
                        "Phone Number: " + pad(SessionData.getPhoneNumber()),
                        "Email: " + pad(SessionData.getEmail())) +

                String.format(format,
                        "Country: " + pad(SessionData.getCountry()),
                        "Province/State: " + pad(SessionData.getProvince()),
                        "City: " + pad(SessionData.getCity())) +

                String.format(format,
                        "Postal Code: " + pad(SessionData.getPostalCode()),
                        "Status: " + SessionData.getBookingStatus(),
                        "Amount: $" + String.format("%.2f", subtotal)) +

                String.format(format,
                        "Discount: $0.00",
                        "Tax: $" + String.format("%.2f", tax),
                        "Total Amount: $" + String.format("%.2f", total));

        reservationSummaryLabel.setText(summary);
    }

    private String formatDate(LocalDate date) {
        return (date != null) ? date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A";
    }
    private String pad(String value) { return value == null ? "N/A" : value; }

    @FXML
    private void handleConfirm(ActionEvent event) {
        javafx.scene.control.Alert confirm = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Booking");
        confirm.setHeaderText(null);
        confirm.setContentText("Are you sure you want to confirm this booking?");
        var result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != javafx.scene.control.ButtonType.OK) {
            LOG.info("Booking confirmation canceled by user.");
            return;
        }

        if (SessionData.getCheckInDate() == null || SessionData.getCheckOutDate() == null) {
            LOG.warning("Confirm blocked: missing dates in SessionData.");
            showAlert("Missing Dates", "Please select both check-in and check-out dates.");
            return;
        }

        try {
            LOG.info("Upserting/validating guest by phone/email (strict).");

            Integer editId = SessionData.getEditReservationId();
            Integer currentGuestId = null;
            if (editId != null && editId > 0) {
                String gid = SessionData.getGuestId();
                if (gid != null && gid.startsWith("G-")) {
                    try {
                        currentGuestId = Integer.parseInt(gid.substring(2));
                    } catch (NumberFormatException ignored) { }
                }
            }

            GuestDAO.UpsertResult up = GuestDAO.upsertByPhoneOrEmailStrict(
                    SessionData.getGuestFirstName(),
                    SessionData.getGuestMiddleName(),
                    SessionData.getGuestLastName(),
                    SessionData.getPhoneNumber(),
                    SessionData.getEmail(),
                    SessionData.getAddress(),
                    SessionData.getCity(),
                    SessionData.getProvince(),
                    SessionData.getCountry(),
                    SessionData.getPostalCode(),
                    currentGuestId
            );

            if (up.conflict) {
                String msg = "The provided phone and email belong to different guests.\n";
                if (up.existingPhoneName != null) msg += "Phone owner: " + up.existingPhoneName + "\n";
                if (up.existingEmailName != null) msg += "Email owner: " + up.existingEmailName + "\n";
                msg += "\nPlease use matching contact info for the same person.";
                LOG.info("Guest conflict: phone/email belong to different guests.");
                showAlert("Contact Conflict", msg);
                return;
            }
            if (up.phoneNameMismatch && up.emailNameMismatch) {
                LOG.info("Both phone & email already in use by other names.");
                showAlert("Phone & Email In Use",
                        "Both the phone number and email already belong to other guests:\n" +
                                "Phone owner: " + up.existingPhoneName + "\n" +
                                "Email owner: " + up.existingEmailName + "\n\n" +
                                "Please correct the name or use different contact details.");
                return;
            }
            if (up.phoneNameMismatch) {
                LOG.info("Phone already in use by " + up.existingPhoneName);
                showAlert("Phone In Use",
                        "That phone number already belongs to: " + up.existingPhoneName +
                                "\nPlease correct the name or use a different phone number.");
                return;
            }
            if (up.emailNameMismatch) {
                LOG.info("Email already in use by " + up.existingEmailName);
                showAlert("Email In Use",
                        "That email already belongs to: " + up.existingEmailName +
                                "\nPlease correct the name or use a different email address.");
                return;
            }

            int guestId = up.guestId;
            SessionData.setGuestId("G-" + guestId);

            if (editId != null && editId > 0) {
                LOG.info("MODIFY flow → updating existing reservation id=" + editId);
                String statusToPersist = "Booked";
                var sel = SessionData.getSelectedReservation();
                if (sel != null && sel.getStatus() != null && !sel.getStatus().isBlank()) {
                    statusToPersist = sel.getStatus();
                }
                ReservationDAO.updateReservation(
                        editId,
                        SessionData.getCheckInDate(),
                        SessionData.getCheckOutDate(),
                        SessionData.getNumberOfPeople(),
                        statusToPersist,
                        SessionData.getSingleRoomCount(),
                        SessionData.getDoubleRoomCount(),
                        SessionData.getDeluxeRoomCount(),
                        SessionData.getPenthouseCount(),
                        guestId
                );
                SessionData.setLastDbReservationId(editId);
                SessionData.clearEditReservationId();
                SessionData.setBookingStatus(statusToPersist);
                LOG.info("Booking status set to '" + statusToPersist + "' → navigating to booking-confirmation.fxml");
            } else {
                LOG.info("NEW flow → creating reservation and allocating rooms.");
                var resultCreate = ReservationDAO.createReservationWithRooms(
                        guestId,
                        SessionData.getCheckInDate(),
                        SessionData.getCheckOutDate(),
                        SessionData.getNumberOfPeople(),
                        SessionData.getSingleRoomCount(),
                        SessionData.getDoubleRoomCount(),
                        SessionData.getDeluxeRoomCount(),
                        SessionData.getPenthouseCount()
                );

                if (!resultCreate.shortageByType.isEmpty()) {
                    StringBuilder sb = new StringBuilder("Not enough rooms available for your dates:\n\n");
                    resultCreate.shortageByType.forEach((t, miss) ->
                            sb.append(t).append(": need ").append(miss).append(" more\n"));
                    LOG.info("Insufficient availability: " + resultCreate.shortageByType);
                    showAlert("Insufficient Availability", sb.toString());
                    return;
                }

                SessionData.setLastDbReservationId(resultCreate.reservationId);
                LOG.info("Reservation created. resId=" + resultCreate.reservationId);
                SessionData.setBookingStatus("Booked");
                LOG.info("Booking status set to 'Booked' → navigating to booking-confirmation.fxml");
            }
        } catch (Exception ex) {
            LoggerUtil.logException("ReservationController.handleConfirm", ex);
            LOG.log(Level.SEVERE, "Failed to save/confirm booking.", ex);
            showAlert("Database Error", "Failed to save booking: " + ex.getMessage());
            return;
        }

        loadScene(event, "/ca/senecacollege/view/guest-kiosk/booking-confirmation.fxml");
    }


    @FXML
    private void handleGoBack(ActionEvent event) {
        LOG.info("Reservation summary → back to guest-information.fxml");
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/guest-information.fxml");
    }

    @FXML
    private void handleExit(ActionEvent event) {
        if (!confirmLeave()) {
            LOG.info("Exit canceled by user.");
            return;
        }

        boolean returnToModify = SessionData.isReturnToModify();
        boolean fromAdmin      = SessionData.isAccessedFromAdmin();

        SessionData.clear();
        LOG.info("SessionData cleared on reservation exit.");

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

        javafx.scene.control.Alert alert =
                new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Exit");
        alert.setHeaderText(null);
        alert.setContentText(msg);

        javafx.scene.control.ButtonType leave = new javafx.scene.control.ButtonType("Leave");
        javafx.scene.control.ButtonType stay  = new javafx.scene.control.ButtonType("Stay");
        alert.getButtonTypes().setAll(leave, stay);

        boolean r = alert.showAndWait().orElse(stay) == leave;
        LOG.fine("confirmLeave result=" + r + " (editing=" + SessionData.isEditing()
                + ", returnToModify=" + SessionData.isReturnToModify() + ")");
        return r;
    }

    private void showAlert(String title, String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Scene scene = new Scene(loader.load());
            Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
            stage.setScene(scene);
            stage.show();
            LOG.info("Loaded scene: " + fxmlPath);
        } catch (IOException e) {
            LoggerUtil.logException("ReservationController.loadScene(" + fxmlPath + ")", e);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
            showAlert("Navigation Error", "Could not load: " + fxmlPath);
        }
    }
}
