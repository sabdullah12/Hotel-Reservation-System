package ca.senecacollege.application.controller.admin;

import ca.senecacollege.application.database.AdminDAO;
import ca.senecacollege.application.model.Admin;
import ca.senecacollege.application.model.SessionData;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AdminLoginController {

    private static final Logger LOG = LoggerUtil.getLogger(AdminLoginController.class);

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    @FXML
    void onLoginClick(ActionEvent event) {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            LOG.warning("Login attempt with missing username or password.");
            showAlert(Alert.AlertType.ERROR, "Please enter both username and password.");
            return;
        }

        Admin admin;
        try {
            admin = AdminDAO.findByCredentials(username, password);
        } catch (Exception e) {
            LoggerUtil.logException("AdminLoginController.onLoginClick/AdminDAO.findByCredentials", e);
            showAlert(Alert.AlertType.ERROR, "Login failed due to a system error.");
            return;
        }

        if (admin == null) {
            LOG.info(() -> "Failed admin login for username='" + username + "'.");
            passwordField.clear();
            showAlert(Alert.AlertType.ERROR, "Invalid username or password.");
            return;
        }

        SessionData.setLoggedInAdmin(admin);
        LOG.info(() -> "Admin '" + admin.getUsername() + "' (id=" + admin.getAdminID() + ") logged in successfully.");
        loadScene(event, "/ca/senecacollege/view/admin/admin-menu.fxml", "Admin Menu");
    }

    @FXML
    void onCancelClick(ActionEvent event) {
        LOG.info("Admin login canceled. Navigating to Main Menu.");
        loadScene(event, "/ca/senecacollege/view/main-menu.fxml", "Main Menu");
    }

    private void loadScene(ActionEvent event, String fxmlPath, String title) {
        try {
            URL fxmlResource = getClass().getResource(fxmlPath);
            if (fxmlResource == null) throw new IOException("FXML not found: " + fxmlPath);
            Parent root = FXMLLoader.load(fxmlResource);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setTitle(title);
            stage.setScene(new Scene(root));
            stage.show();
            LOG.info(() -> "Loaded scene: " + fxmlPath + " (" + title + ")");
        } catch (IOException e) {
            LoggerUtil.logException("AdminLoginController.loadScene(" + fxmlPath + ")", e);
            showAlert(Alert.AlertType.ERROR, "Failed to load: " + fxmlPath);
            LOG.log(Level.SEVERE, "Failed to load FXML: " + fxmlPath, e);
        }
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setTitle("Admin Login");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
