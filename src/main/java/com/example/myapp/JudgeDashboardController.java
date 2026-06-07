package com.example.myapp;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import java.io.IOException;

public class JudgeDashboardController {

    @FXML private BorderPane mainBorderPane;
    @FXML private Label judgeNameLabel, welcomeLabel;
    @FXML private Button logoutButton, btnViewCases, btnViewRoster, btnCreateSummon, btnMyProfile, homeDashboardButton;

    private String currentJudgeId;
    private Parent defaultHomeView;
    private String pendingName;

    @FXML
    public void initialize() {
        logoutButton.setOnAction(e -> handleLogout());
        homeDashboardButton.setOnAction(e -> handleHomeClick());

        btnViewCases.setOnAction(this::handleViewCases);
        btnViewRoster.setOnAction(this::handleViewRoster);
        btnCreateSummon.setOnAction(this::handleCreateSummon);
        btnMyProfile.setOnAction(this::handleMyProfile);

        Platform.runLater(() -> {
            defaultHomeView = (Parent) mainBorderPane.getCenter();
            if (pendingName != null) applyJudgeData(pendingName);
        });
    }

    // --- Navigation Handlers ---

    @FXML
    private void handleViewCases(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/JudgeCasesView.fxml"));
            Parent view = loader.load();
            JudgeCasesController controller = loader.getController();
            controller.setJudgeId(this.currentJudgeId);
            mainBorderPane.setCenter(view);
        } catch (IOException e) {
            handleError("View Cases", e);
        }
    }

    @FXML
    private void handleViewRoster(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/JudgeRosterView.fxml"));
            Parent view = loader.load();

            // UPDATED: Pass the judge ID to the roster controller
            JudgeRosterViewController controller = loader.getController();
            controller.setJudgeId(this.currentJudgeId);

            mainBorderPane.setCenter(view);
        } catch (IOException e) {
            handleError("Roster View", e);
        }
    }

    @FXML
    private void handleCreateSummon(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/CreateSummonForm.fxml"));
            Parent view = loader.load();
            CreateSummonController controller = loader.getController();
            controller.setJudgeId(this.currentJudgeId);
            mainBorderPane.setCenter(view);
        } catch (IOException e) {
            handleError("Create Summon Form", e);
        }
    }

    @FXML
    private void handleMyProfile(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/JudgeProfileForm.fxml"));
            Parent view = loader.load();
            JudgeProfileController controller = loader.getController();
            controller.setJudgeId(this.currentJudgeId);
            mainBorderPane.setCenter(view);
        } catch (IOException e) {
            handleError("My Profile", e);
        }
    }

    private void handleError(String viewName, Exception e) {
        e.printStackTrace();
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Navigation Error");
        alert.setHeaderText(null);
        alert.setContentText("Could not load " + viewName + ": " + e.getMessage());
        alert.showAndWait();
    }

    // --- Utility Methods ---

    public void setJudgeData(String name, String id) {
        this.currentJudgeId = id;
        this.pendingName = name;
        if (judgeNameLabel != null) applyJudgeData(name);
    }

    private void applyJudgeData(String name) {
        judgeNameLabel.setText(name.toUpperCase());
        welcomeLabel.setText("Welcome, " + name);
    }

    private void handleHomeClick() {
        if (defaultHomeView != null) mainBorderPane.setCenter(defaultHomeView);
    }

    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/LoginPage.fxml"));
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(loader.load()));
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }
}