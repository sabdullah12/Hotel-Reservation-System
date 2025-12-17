package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.database.RoomDAO;
import ca.senecacollege.application.model.ReservationWithGuest;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CheckInConfirmationController {

    private static final Logger LOG = LoggerUtil.getLogger(CheckInConfirmationController.class);

    @FXML private Label roomNumberLabel;

    @FXML
    public void initialize() {
        LOG.info("CheckInConfirmationController initialized.");
        ReservationWithGuest sel = SessionData.getSelectedReservation();

        if (sel == null) {
            LOG.warning("No reservation selected for check-in confirmation.");
            roomNumberLabel.setText("No reservation selected.");
            return;
        }

        int reservationId = sel.getReservationId();
        LOG.info("Loading assigned rooms for reservationId=" + reservationId);

        StringBuilder sb = new StringBuilder();

        try {
            List<RoomDAO.RoomInfo> rooms = RoomDAO.getAssignedRoomsWithType(reservationId);

            if (rooms == null || rooms.isEmpty()) {
                LOG.info("No rooms linked to reservationId=" + reservationId);
                sb.append("No rooms linked to this reservation.\n");
            } else {
                LOG.info("Found " + rooms.size() + " room(s) for reservationId=" + reservationId);
                for (RoomDAO.RoomInfo ri : rooms) {
                    sb.append(formatRoomType(ri.roomType))
                            .append(" - ")
                            .append(ri.roomNumber)
                            .append("\n");
                }
            }
        } catch (SQLException e) {
            LoggerUtil.logException("CheckInConfirmationController.initialize/RoomDAO.getAssignedRoomsWithType", e);
            LOG.log(Level.SEVERE, "SQL error while loading rooms for reservationId=" + reservationId, e);
            sb.append("Error loading rooms: ").append(e.getMessage());
        }

        roomNumberLabel.setText(sb.toString().trim());
    }

    private String formatRoomType(String dbType) {
        return switch (dbType) {
            case "SINGLE"    -> "Single Room (2 Guests)";
            case "DOUBLE"    -> "Double Room (4 Guests)";
            case "DELUXE"    -> "Deluxe Room (2 Guests)";
            case "PENTHOUSE" -> "Penthouse (2 Guests)";
            default          -> dbType;
        };
    }

    @FXML
    void handleExit(ActionEvent event) throws IOException {
        LOG.info("Exiting Check-In Confirmation → Reservation Search view.");
        Parent root = FXMLLoader.load(getClass().getResource("/ca/senecacollege/view/admin/reservation-search.fxml"));
        Stage stage = (Stage)((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.show();
    }
}
