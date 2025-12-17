package ca.senecacollege.application.controller.guest;

import ca.senecacollege.application.database.RoomDAO;
import ca.senecacollege.application.model.SessionData;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class BookingConfirmationController {

    @FXML
    private Label roomNumberLabel;

    private Stage stage;
    private Scene scene;


    private static final Logger logger = Logger.getLogger(BookingConfirmationController.class.getName());
    static {
        try {
            FileHandler fileHandler = new FileHandler("logs/hotel_app.log", true);
            fileHandler.setFormatter(new SimpleFormatter());
            logger.addHandler(fileHandler);
            logger.setUseParentHandlers(false);
        } catch (IOException e) {
            System.err.println("⚠️ Failed to initialize logger: " + e.getMessage());
        }
    }

    @FXML
    public void initialize() {
        StringBuilder sb = new StringBuilder();

        Integer resId = SessionData.getLastDbReservationId();
        if (resId != null && resId > 0) {
            try {
                var rooms = RoomDAO.getAssignedRoomsWithType(resId);
                if (!rooms.isEmpty()) {
                    for (RoomDAO.RoomInfo ri : rooms) {
                        sb.append(formatRoomType(ri.roomType))
                                .append(" - ")
                                .append(ri.roomNumber)
                                .append("\n");
                    }
                    logger.info("Loaded assigned rooms for reservation ID: " + resId);
                } else {
                    sb.append("No rooms assigned yet.\n");
                    logger.warning("No rooms assigned for reservation ID: " + resId);
                }
            } catch (SQLException ex) {
                sb.append("Could not load assigned rooms (").append(ex.getMessage()).append(")\n");
                logger.log(Level.SEVERE, "Error loading assigned rooms for reservation ID: " + resId, ex);
            }
        } else {
            sb.append("Reservation saved, but ID not available for room list.\n");
            logger.warning("Reservation ID not available when displaying booking confirmation.");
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

        boolean returnToModify = SessionData.isReturnToModify();
        boolean fromAdmin      = SessionData.isAccessedFromAdmin();


        SessionData.clear();
        logger.info("Session data cleared after booking confirmation exit.");

        String path;
        if (returnToModify) {
            path = "/ca/senecacollege/view/admin/modify-reservation/reservation-search-modify.fxml";
            logger.info("Navigating back to Modify Reservation screen.");
        } else if (fromAdmin) {
            path = "/ca/senecacollege/view/admin/admin-menu.fxml";
            logger.info("Navigating back to Admin Menu.");
        } else {
            path = "/ca/senecacollege/view/main-menu.fxml";
            logger.info("Navigating back to Main Menu.");
        }

        var url = getClass().getResource(path);
        if (url == null) {
            logger.severe("FXML not found: " + path);
            throw new IOException("FXML not found: " + path);
        }

        Parent root = FXMLLoader.load(url);
        stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }
}
