module ca.senecacollege.application {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires java.sql;


    opens ca.senecacollege.application.controller to javafx.fxml;
    opens ca.senecacollege.application.controller.admin to javafx.fxml;
    opens ca.senecacollege.application.controller.guest to javafx.fxml;
    opens ca.senecacollege.application.controller.feedback to javafx.fxml;
    opens ca.senecacollege.application to javafx.fxml;

    exports ca.senecacollege.application;
}