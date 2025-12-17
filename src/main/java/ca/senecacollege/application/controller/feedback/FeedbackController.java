package ca.senecacollege.application.controller.feedback;

import ca.senecacollege.application.database.FeedbackDAO;
import ca.senecacollege.application.database.ReservationDAO;
import ca.senecacollege.application.model.Feedback;
import ca.senecacollege.application.model.ReservationWithGuest;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FeedbackController {

    private static final Logger LOG = LoggerUtil.getLogger(FeedbackController.class);

    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField reservationIdField;
    @FXML private TextArea commentsArea;

    @FXML private ToggleGroup ratingGroup;
    @FXML private RadioButton r1, r2, r3, r4, r5;

    @FXML
    public void initialize() {
        LOG.info("FeedbackController initialized.");
        if (ratingGroup == null) ratingGroup = new ToggleGroup();
        if (r1 != null) r1.setToggleGroup(ratingGroup);
        if (r2 != null) r2.setToggleGroup(ratingGroup);
        if (r3 != null) r3.setToggleGroup(ratingGroup);
        if (r4 != null) r4.setToggleGroup(ratingGroup);
        if (r5 != null) r5.setToggleGroup(ratingGroup);
        ReservationWithGuest sel = SessionData.getSelectedReservation();
        if (sel == null) {
            LOG.warning("No selected reservation; redirecting to feedback query.");
            Platform.runLater(() -> {
                info("No guest selected", "Please choose a guest first.");
                go("/ca/senecacollege/view/feedback/feedback-query.fxml", null);
            });
            return;
        }
        nameField.setText(sel.getGuestName());
        phoneField.setText(sel.getPhoneNumber());
        reservationIdField.setText(String.valueOf(sel.getReservationId()));
        Feedback prev = SessionData.getFeedbackFor(sel.getReservationId());
        if (prev != null) {
            LOG.info("Preloading existing feedback for resId=" + sel.getReservationId());
            commentsArea.setText(prev.getComments());
            switch (prev.getRating()) {
                case 1 -> { if (r1 != null) r1.setSelected(true); }
                case 2 -> { if (r2 != null) r2.setSelected(true); }
                case 3 -> { if (r3 != null) r3.setSelected(true); }
                case 4 -> { if (r4 != null) r4.setSelected(true); }
                case 5 -> { if (r5 != null) r5.setSelected(true); }
                default -> { }
            }
        }
    }

    @FXML
    void onSubmit(ActionEvent e) {
        if (!confirm("Confirm Submission", "Are you sure you want to submit this feedback?")) {
            LOG.info("Feedback submission canceled by user.");
            return;
        }
        ReservationWithGuest sel = SessionData.getSelectedReservation();
        if (sel == null) {
            LOG.warning("Submit clicked with no selected reservation.");
            return;
        }
        if (sel.getStatus() == null || !sel.getStatus().equalsIgnoreCase("Checked Out")) {
            LOG.info("Feedback blocked: reservation not checked out. resId=" + sel.getReservationId()
                    + " status=" + sel.getStatus());
            info("Not eligible yet", "Feedback is available only after checkout.");
            return;
        }
        int rating = getSelectedRating();
        if (rating == 0) {
            LOG.info("Feedback submission missing rating.");
            info("Missing rating", "Please choose a rating (1–5).");
            return;
        }

        String name = nameField.getText();
        String phone = phoneField.getText();
        String comments = commentsArea.getText() == null ? "" : commentsArea.getText().trim();

        Integer dbGuestId = null;
        try {
            dbGuestId = ReservationDAO.findGuestIdByReservation(sel.getReservationId());
        } catch (SQLException ex) {
            LoggerUtil.logException("FeedbackController.onSubmit/ReservationDAO.findGuestIdByReservation", ex);
            LOG.log(Level.SEVERE, "Failed to resolve DB guest for resId=" + sel.getReservationId(), ex);
        }
        if (dbGuestId == null) {
            String gid = sel.getGuestId();
            if (gid != null && gid.startsWith("DB-")) {
                try { dbGuestId = Integer.parseInt(gid.substring(3)); }
                catch (NumberFormatException ignored) { }
            }
        }

        if (dbGuestId != null) {
            try {
                int feedbackId = FeedbackDAO.insert(dbGuestId, sel.getReservationId(), comments, rating);
                Feedback f = new Feedback(feedbackId, sel.getReservationId(), name, phone, comments, rating);
                SessionData.saveFeedback(f);
                LOG.info("Inserted feedback into DB for resId=" + sel.getReservationId() + ", guestId=" + dbGuestId + ", feedbackId=" + feedbackId);
                info("Feedback saved", "Thank You!");
                go("/ca/senecacollege/view/main-menu.fxml", e);
                return;
            } catch (SQLException ex) {
                LoggerUtil.logException("FeedbackController.onSubmit/FeedbackDAO.insert", ex);
                LOG.log(Level.SEVERE, "Failed to insert feedback into DB.", ex);
                Feedback f = new Feedback(-1, sel.getReservationId(), name, phone, comments, rating);
                SessionData.saveFeedback(f);
                info("Warning", "Saved locally, but failed to save feedback to the database: " + ex.getMessage());
                go("/ca/senecacollege/view/main-menu.fxml", e);
                return;
            }
        } else {
            LOG.warning("Could not resolve DB guest ID; keeping feedback only in memory for resId=" + sel.getReservationId());
            Feedback f = new Feedback(-1, sel.getReservationId(), name, phone, comments, rating);
            SessionData.saveFeedback(f);
            info("Warning", "Saved locally, but couldn’t find DB guest for this reservation yet.");
            go("/ca/senecacollege/view/main-menu.fxml", e);
        }
    }

    @FXML
    void onGoBack(ActionEvent e) {
        if (!confirm("Unsaved Progress", "Are you sure? Any unsaved progress will be lost.")) {
            LOG.info("Go back canceled by user.");
            return;
        }
        LOG.info("Feedback → back to feedback-query.");
        go("/ca/senecacollege/view/feedback/feedback-query.fxml", e);
    }

    @FXML
    void onExit(ActionEvent e) {
        if (!confirm("Unsaved Progress", "Are you sure? Any unsaved progress will be lost.")) {
            LOG.info("Exit canceled by user.");
            return;
        }
        LOG.info("Feedback → exit to main menu.");
        go("/ca/senecacollege/view/main-menu.fxml", e);
    }

    private int getSelectedRating() {
        Toggle t = (ratingGroup == null) ? null : ratingGroup.getSelectedToggle();
        if (t == null) return 0;
        if (t == r1) return 1;
        if (t == r2) return 2;
        if (t == r3) return 3;
        if (t == r4) return 4;
        if (t == r5) return 5;
        return 0;
    }

    private void info(String header, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Info");
        a.setHeaderText(header);
        a.setContentText(msg);
        a.showAndWait();
    }

    private boolean confirm(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        return a.showAndWait().filter(response -> response == ButtonType.OK).isPresent();
    }

    private void go(String fxml, ActionEvent e) {
        Platform.runLater(() -> {
            try {
                Parent root = FXMLLoader.load(getClass().getResource(fxml));
                Stage stage = null;
                if (e != null) {
                    stage = (Stage) ((Node) e.getSource()).getScene().getWindow();
                }
                if (stage == null && nameField != null && nameField.getScene() != null) {
                    stage = (Stage) nameField.getScene().getWindow();
                }
                if (stage == null) {
                    stage = (Stage) Window.getWindows().stream()
                            .filter(w -> w instanceof Stage && w.isShowing())
                            .findFirst()
                            .orElse(null);
                }
                if (stage == null) {
                    LOG.severe("No active window found for navigation.");
                    info("Navigation Error", "No active window found to display the next screen.");
                    return;
                }
                stage.setScene(new Scene(root));
                stage.setTitle("Hotel Kiosk System");
                stage.show();
                LOG.info("Loaded scene: " + fxml);
            } catch (IOException ex) {
                LoggerUtil.logException("FeedbackController.go(" + fxml + ")", ex);
                LOG.log(Level.SEVERE, "Failed to load FXML: " + fxml, ex);
                new Alert(Alert.AlertType.ERROR, "Failed to open the requested screen.").showAndWait();
            }
        });
    }
}
