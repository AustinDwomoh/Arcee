module edu.augustana.csc305.project {
    // JavaFX modules
    requires javafx.controls;
    requires javafx.graphics;
    requires javafx.base;
    requires javafx.fxml;

    // Libraries
    requires com.google.gson;
    requires atlantafx.base;
    requires java.sql;
    requires org.xerial.sqlitejdbc;
    requires java.desktop;
    requires itextpdf;
    requires org.controlsfx.controls;
    requires quartz;        
    requires dotenv.java;
    requires java.net.http;
    requires resend.java;

    // Open for FXML + Gson
    opens edu.augustana.csc305.project.controller to quartz;

    opens edu.augustana.csc305.project.views to javafx.fxml;
    opens edu.augustana.csc305.project.models to com.google.gson;

    // Export your UI package
    exports edu.augustana.csc305.project.views;
}
