package ca.senecacollege.application.controller;

import ca.senecacollege.application.model.SessionData;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Slider;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class MainMenuController {

    private Stage stage;
    private Scene scene;

    private static final Logger logger = Logger.getLogger(MainMenuController.class.getName());

    static {
        try {
            FileHandler fh = new FileHandler("logs/admin_activity.log", true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
            logger.setUseParentHandlers(false);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML private AnchorPane videoContainer;
    @FXML private MediaView mediaView;
    @FXML private HBox controls;
    @FXML private Slider progress;

    private MediaPlayer mediaPlayer;
    private PauseTransition hideDelay;
    private FadeTransition fadeIn, fadeOut;
    private boolean mediaInitialized = false;
    private int initAttempts = 0;

    @FXML
    public void initialize() {
        mediaView.setPreserveRatio(true);
        mediaView.fitWidthProperty().bind(videoContainer.widthProperty());
        mediaView.fitHeightProperty().bind(videoContainer.heightProperty());

        videoContainer.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                Window w = newScene.getWindow();
                if (w != null) {
                    w.addEventHandler(WindowEvent.WINDOW_SHOWN, ev -> attemptInitMedia());
                } else {
                    newScene.windowProperty().addListener((o, ow, nw) -> {
                        if (nw != null) {
                            ((Window) nw).addEventHandler(WindowEvent.WINDOW_SHOWN, ev -> attemptInitMedia());
                        }
                    });
                }
            }
        });

        videoContainer.widthProperty().addListener((o, ov, nv) -> {
            if (!mediaInitialized && nv.doubleValue() > 1 && videoContainer.getHeight() > 1) attemptInitMedia();
        });
        videoContainer.heightProperty().addListener((o, ov, nv) -> {
            if (!mediaInitialized && nv.doubleValue() > 1 && videoContainer.getWidth() > 1) attemptInitMedia();
        });

        Platform.runLater(this::attemptInitMedia);

        fadeIn = new FadeTransition(Duration.millis(150), controls);
        fadeIn.setFromValue(0); fadeIn.setToValue(1);
        fadeOut = new FadeTransition(Duration.millis(200), controls);
        fadeOut.setFromValue(1); fadeOut.setToValue(0);

        hideDelay = new PauseTransition(Duration.seconds(2.5));
        hideDelay.setOnFinished(e -> { fadeOut.play(); fadeOut.setOnFinished(x -> controls.setVisible(false)); });

        videoContainer.setOnMouseMoved(e -> showControls());
        controls.setOnMouseEntered(e -> showControls());
        controls.setOnMouseMoved(e -> showControls());
        StackPane.setAlignment(controls, Pos.BOTTOM_CENTER);
        StackPane.setMargin(controls, new Insets(0, 0, 12, 0));
    }

    private void attemptInitMedia() {
        if (mediaInitialized) return;
        if (videoContainer.getWidth() <= 1 || videoContainer.getHeight() <= 1) { retryInit(); return; }
        URL url = getClass().getResource("/videos/Hotel-Guide.mp4");
        if (url == null) { logger.severe("Video not found at /videos/Hotel-Guide.mp4"); return; }
        Media media = new Media(url.toExternalForm());
        media.setOnError(() -> { logger.severe("Media error: " + media.getError()); retryInit(); });

        mediaPlayer = new MediaPlayer(media);
        mediaPlayer.setOnError(() -> { logger.severe("MediaPlayer error: " + mediaPlayer.getError()); stopAndDisposeVideo(); retryInit(); });
        mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
        mediaView.setMediaPlayer(mediaPlayer);
        mediaPlayer.setAutoPlay(false);

        mediaPlayer.statusProperty().addListener((o, a, s) -> {
            if (s == MediaPlayer.Status.HALTED) { logger.severe("MediaPlayer halted"); stopAndDisposeVideo(); retryInit(); }
        });

        mediaPlayer.setOnReady(() -> {
            progress.setValue(0);
            Platform.runLater(() -> {
                mediaPlayer.seek(Duration.ZERO);
                mediaPlayer.play();
                mediaPlayer.pause();
                mediaInitialized = true;
                initAttempts = 0;
            });
        });
        mediaPlayer.setOnStalled(this::retryInit);
        mediaPlayer.play();
        mediaPlayer.pause();

        mediaPlayer.currentTimeProperty().addListener((o, a, b) -> {
            if (mediaPlayer.getTotalDuration() != null && !progress.isValueChanging()) {
                double pct = b.toMillis() / mediaPlayer.getTotalDuration().toMillis() * 100.0;
                progress.setValue(pct);
            }
        });
        progress.valueChangingProperty().addListener((o, was, is) -> {
            if (!is && mediaPlayer.getTotalDuration() != null) {
                mediaPlayer.seek(mediaPlayer.getTotalDuration().multiply(progress.getValue() / 100.0));
            }
        });
        progress.setOnMouseReleased(e -> {
            if (mediaPlayer.getTotalDuration() != null) {
                mediaPlayer.seek(mediaPlayer.getTotalDuration().multiply(progress.getValue() / 100.0));
            }
        });
    }

    private void retryInit() {
        if (mediaInitialized) return;
        if (initAttempts >= 5) { logger.severe("Media init failed after retries"); return; }
        initAttempts++;
        javafx.animation.Timeline t = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(Duration.millis(200 + initAttempts * 150), e -> attemptInitMedia())
        );
        t.setCycleCount(1);
        t.play();
    }

    private void showControls() {
        hideDelay.stop();
        if (!controls.isVisible()) { controls.setVisible(true); fadeIn.playFromStart(); }
        hideDelay.playFromStart();
    }

    @FXML void onPlayClick(ActionEvent e) { if (mediaPlayer != null) mediaPlayer.play(); }
    @FXML void onPauseClick(ActionEvent e) { if (mediaPlayer != null) mediaPlayer.pause(); }
    @FXML void onStopClick(ActionEvent e)  { if (mediaPlayer != null) mediaPlayer.stop(); }
    @FXML void onMuteToggle(ActionEvent e) { if (mediaPlayer != null) mediaPlayer.setMute(!mediaPlayer.isMute()); }

    private void stopAndDisposeVideo() {
        if (mediaPlayer != null) {
            try { mediaPlayer.stop(); }
            finally {
                mediaView.setMediaPlayer(null);
                mediaPlayer.dispose();
                mediaPlayer = null;
                mediaInitialized = false;
            }
        } else {
            mediaInitialized = false;
        }
    }

    @FXML
    void onContinueClick(ActionEvent event) {
        SessionData.setAccessedFromAdmin(false);
        logger.info("Guest kiosk started from main menu.");
        loadScene(event, "/ca/senecacollege/view/guest-kiosk/number-of-people.fxml");
    }

    @FXML
    void onFeedbackClick(ActionEvent event) {
        logger.info("Feedback form accessed from main menu.");
        loadScene(event, "/ca/senecacollege/view/feedback/feedback-query.fxml");
    }

    @FXML
    void onAdminLoginClick(ActionEvent event) {
        logger.info("Admin login page accessed from main menu.");
        loadScene(event, "/ca/senecacollege/view/admin/admin-login.fxml");
    }

    private void loadScene(ActionEvent event, String fxmlPath) {
        try {
            stopAndDisposeVideo();
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            scene = new Scene(root);
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            logger.severe("Failed to load scene: " + fxmlPath + " | Exception: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
