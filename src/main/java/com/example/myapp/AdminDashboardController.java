package com.example.myapp;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class AdminDashboardController {

    @FXML private BorderPane mainBorderPane;
    @FXML private Label dateLabel, adminNameLabel, welcomeLabel;
    @FXML private Button logoutButton, dashboardHomeButton, registerLawyerButton, changeStatusButton, btnAssignJudge;

    private int adminCourtId = -1; // Default to -1 (Not set)

    @FXML
    public void initialize() {
        dateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        logoutButton.setOnAction(event -> handleLogout());
        dashboardHomeButton.setOnAction(event -> handleHomeClick());
        registerLawyerButton.setOnAction(event -> handleRegisterLawyerClick());
        changeStatusButton.setOnAction(event -> handleChangeStatusClick());
        btnAssignJudge.setOnAction(event -> handleAssignJudgeClick());
        // REMOVED: handleHomeClick() from here to prevent premature loading
    }

    public void setAdminData(String name, int courtId) {
        this.adminNameLabel.setText(name.toUpperCase());
        this.welcomeLabel.setText("Welcome, " + name);
        this.adminCourtId = courtId;
        handleHomeClick(); // Load home only after ID is set
    }

    @FXML
    private void handleHomeClick() {
        if (this.adminCourtId == -1) return; // Prevent loading with invalid ID
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("Home.fxml"));
            mainBorderPane.setCenter(loader.load());
            HomeController controller = loader.getController();
            if (controller != null) {
                controller.setCourtId(this.adminCourtId);
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML private void handleRegisterLawyerClick() { loadCenterView("RegisterLawyerForm.fxml"); }
    @FXML private void handleChangeStatusClick() { loadCenterView("UpdateLawyerStatusForm.fxml"); }

    @FXML
    private void handleAssignJudgeClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("AssignJudgeForm.fxml"));
            mainBorderPane.setCenter(loader.load());
            AssignJudgeController controller = loader.getController();
            if (controller != null) controller.setCourtId(this.adminCourtId);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadCenterView(String fxmlName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlName));
            mainBorderPane.setCenter(loader.load());
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleLogout() {
        try {
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("LoginPage.fxml"));
            stage.setScene(new Scene(loader.load()));
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}