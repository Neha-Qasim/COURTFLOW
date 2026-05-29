package com.example.myapp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        // Load the login page FXML layout
        FXMLLoader fxmlLoader = new FXMLLoader(Main.class.getResource("loginPage.fxml"));

        // Set the scene size exactly to match the login card bounds (500 width, 750 height)
        Scene scene = new Scene(fxmlLoader.load(), 500, 750);

        stage.setTitle("Judicial Management System - Secure Login");
        stage.setScene(scene);

        // Prevent the user from resizing or maximizing the window to keep the UI intact
        stage.setResizable(false);

        // Force the application window to open exactly in the center of the computer screen
        stage.centerOnScreen();

        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}