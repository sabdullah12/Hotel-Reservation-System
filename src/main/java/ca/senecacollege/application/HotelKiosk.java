package ca.senecacollege.application;

import ca.senecacollege.application.database.AdminDAO;
import ca.senecacollege.application.database.DatabaseInitializer;
import ca.senecacollege.application.database.RoomDAO;
import ca.senecacollege.application.util.LoggerUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HotelKiosk extends Application {
    private static final Logger LOG = LoggerUtil.getLogger(HotelKiosk.class);

    @Override
    public void start(Stage stage) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            LoggerUtil.logException("Uncaught exception in thread " + t.getName(), e);
            LOG.log(Level.SEVERE, "Uncaught exception in thread " + t.getName(), e);
        });

        LOG.info("=== Hotel Kiosk – Application starting ===");

        try {
            DatabaseInitializer.initialize();
            LOG.info("Database initialized.");
        } catch (Exception e) {
            LoggerUtil.logException("HelloApplication.start: DatabaseInitializer.initialize()", e);
            LOG.log(Level.SEVERE, "Database initialization failed.", e);
        }

        try {
            RoomDAO.seedIfEmpty();
            LOG.info("Room seeding check completed.");
        } catch (Exception e) {
            LoggerUtil.logException("HelloApplication.start: RoomDAO.seedIfEmpty()", e);
            LOG.log(Level.SEVERE, "Room seeding failed.", e);
        }

        try {
            AdminDAO.seedDefaults();
            LOG.info("Admin defaults seed check completed.");
        } catch (Exception e) {
            LoggerUtil.logException("HelloApplication.start: AdminDAO.seedDefaults()", e);
            LOG.log(Level.SEVERE, "Admin seeding failed.", e);
        }

        final String fxml = "/ca/senecacollege/view/main-menu.fxml";
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(fxmlLoader.load());
            stage.setTitle("Hotel Kiosk System");
            stage.setScene(scene);
            Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
            double targetW = bounds.getWidth() * 0.90;
            double targetH = bounds.getHeight() * 0.90;
            stage.setWidth(targetW);
            stage.setHeight(targetH);
            stage.setX(bounds.getMinX() + (bounds.getWidth() - targetW) / 2.0);
            stage.setY(bounds.getMinY() + (bounds.getHeight() - targetH) / 2.0);
            stage.setResizable(false);
            LOG.info(String.format("Primary stage shown with %s at 90%%: %.0fx%.0f on screen %.0fx%.0f",
                    fxml, targetW, targetH, bounds.getWidth(), bounds.getHeight()));
            stage.show();
        } catch (IOException e) {
            LoggerUtil.logException("HelloApplication.start: load " + fxml, e);
            LOG.log(Level.SEVERE, "Failed to load initial scene: " + fxml, e);
        }
    }

    @Override
    public void stop() {
        LOG.info("=== Hotel Kiosk – Application stopping ===");
    }

    public static void main(String[] args) {
        launch();
    }
}
