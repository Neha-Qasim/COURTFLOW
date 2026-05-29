module com.example.myapp {
    requires javafx.controls;
    requires javafx.fxml;

    requires com.dlsc.formsfx;
    requires java.sql;
    requires jbcrypt;

    opens com.example.myapp to javafx.fxml;
    exports com.example.myapp;
}