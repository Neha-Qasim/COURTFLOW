package com.example.myapp;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class AdminDashboardController {

    @FXML private BorderPane mainBorderPane;
    @FXML private Label dateLabel;
    @FXML private Label adminNameLabel;
    @FXML private Label welcomeLabel;

    @FXML private Button logoutButton;
    @FXML private Button dashboardHomeButton;
    @FXML private Button registerLawyerButton;
    @FXML private Button changeStatusButton;


    private Parent defaultHomeView;

    @FXML
    public void initialize() {
        // Live system date tracker component context
        LocalDate now = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        dateLabel.setText(now.format(formatter));

        // Core dynamic operations wiring
        logoutButton.setOnAction(event -> handleLogout());
        dashboardHomeButton.setOnAction(event -> handleHomeClick());
        registerLawyerButton.setOnAction(event -> handleRegisterLawyerClick());
        changeStatusButton.setOnAction(event -> handleChangeStatusClick());



        // Save home viewport bounds context
        javafx.application.Platform.runLater(() -> {
            defaultHomeView = (Parent) mainBorderPane.getCenter();
        });
    }

    public void setAdminData(String name) {
        adminNameLabel.setText(name.toUpperCase());
        welcomeLabel.setText("Welcome, " + name);
    }

    @FXML
    private void handleHomeClick() {
        if (defaultHomeView != null) {
            mainBorderPane.setCenter(defaultHomeView);
        }
    }

    @FXML
    private void handleRegisterLawyerClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("RegisterLawyerForm.fxml"));
            mainBorderPane.setCenter(loader.load());
            System.out.println("Center view updated: RegisterLawyerForm.fxml loaded safely.");
        } catch (IOException e) {
            System.err.println("Failed to swap workspace center layout bounds container.");
            e.printStackTrace();
        }
    }
    @FXML
    private void handleChangeStatusClick() {
        try {
            // Naya UI Form load hoga center pane mein (Yeh form hum agle step mein banayein ge)
            FXMLLoader loader = new FXMLLoader(getClass().getResource("UpdateLawyerStatusForm.fxml"));
            mainBorderPane.setCenter(loader.load());
            System.out.println("Navigation: Swapped workspace center layout to UpdateLawyerStatusForm.");
        } catch (IOException e) {
            System.err.println("Navigation error: Unable to locate or render UpdateLawyerStatusForm.fxml.");
            e.printStackTrace();
        }
    }

    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/LoginPage.fxml"));
            Parent loginRoot = loader.load();
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(loginRoot));
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}