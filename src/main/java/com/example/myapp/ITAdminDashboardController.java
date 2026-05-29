package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ITAdminDashboardController {

    @FXML private Label dateLabel;
    @FXML private Label adminNameLabel;
    @FXML private Label welcomeLabel;
    @FXML private BorderPane mainBorderPane;
    @FXML private Button logoutButton;
    @FXML private Button addJudgeButton;
    @FXML private Button dashboardButton;
    @FXML private Button addStenographerButton;
    @FXML private Button addAdminButton;
    @FXML private Button changePasswordButton;
    @FXML private Button changeStatusButton;

    // NEW: Analytical Cards Labels Injection Nodes
    @FXML private Label courtCountLabel;
    @FXML private Label judgeCountLabel;
    @FXML private Label adminCountLabel;
    @FXML private Label stenoCountLabel;

    private Parent defaultDashboardView;

    @FXML
    public void initialize() {
        LocalDate now = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        dateLabel.setText(now.format(formatter));

        logoutButton.setOnAction(event -> handleLogoutRouting());
        addJudgeButton.setOnAction(event -> handleAddJudgeMenuClick());
        dashboardButton.setOnAction(event -> handleDashboardHomeClick());
        addStenographerButton.setOnAction(event -> handleAddStenographerMenuClick());
        addAdminButton.setOnAction(event -> handleAddAdminMenuClick());
        changePasswordButton.setOnAction(event -> handleChangePasswordMenuClick());


        // Initializing data values from database directly at start context
        refreshMetrics();

        javafx.application.Platform.runLater(() -> {
            defaultDashboardView = (Parent) mainBorderPane.getCenter();
        });
    }

    /**
     * Executes the structural PL/SQL procedure block to synchronize dynamic system matrix elements.
     */
    private void refreshMetrics() {
        String aggregateQuery = "{CALL get_dashboard_counts_procedure(?, ?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(aggregateQuery)) {

            if (conn == null) {
                System.err.println("Dashboard metric engine connection pipeline error.");
                return;
            }

            stmt.registerOutParameter(1, Types.INTEGER);
            stmt.registerOutParameter(2, Types.INTEGER);
            stmt.registerOutParameter(3, Types.INTEGER);
            stmt.registerOutParameter(4, Types.INTEGER);

            stmt.execute();

            // Mapping raw database response codes into the visual presentation controls
            courtCountLabel.setText(String.valueOf(stmt.getInt(1)));
            judgeCountLabel.setText(String.valueOf(stmt.getInt(2)));
            adminCountLabel.setText(String.valueOf(stmt.getInt(3)));
            stenoCountLabel.setText(String.valueOf(stmt.getInt(4)));

            System.out.println("System analytics log successfully synchronized with local schema bounds.");

        } catch (SQLException e) {
            System.err.println("Failed to fetch relational summary aggregation counts.");
            e.printStackTrace();
        }
    }

    public void setUserData(String name) {
        adminNameLabel.setText(name.toUpperCase());
        welcomeLabel.setText("Welcome, " + name);
    }

    @FXML
    private void handleDashboardHomeClick() {
        if (defaultDashboardView != null) {
            mainBorderPane.setCenter(defaultDashboardView);
            // Refresh counts every time admin rolls back to homepage dashboard tracking
            refreshMetrics();
        }
    }

    @FXML
    private void handleAddCourtMenuClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/AddCourtForm.fxml"));
            mainBorderPane.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddJudgeMenuClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/AddJudgeForm.fxml"));
            mainBorderPane.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddStenographerMenuClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/AddStenographerForm.fxml"));
            mainBorderPane.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddAdminMenuClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/AddAdminForm.fxml"));
            mainBorderPane.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleChangePasswordMenuClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/ChangePasswordForm.fxml"));
            mainBorderPane.setCenter(loader.load());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    private void handleLogoutRouting() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/LoginPage.fxml"));
            Parent loginRoot = loader.load();
            Stage currentStage = (Stage) logoutButton.getScene().getWindow();
            currentStage.setScene(new Scene(loginRoot));
            currentStage.centerOnScreen();
            currentStage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    @FXML
    private void handleChangeStatusMenuClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/UpdateUserStatusForm.fxml"));
            mainBorderPane.setCenter(loader.load());
            System.out.println("Navigation successful: Swapped center view to UpdateStatusForm.");
        } catch (IOException e) {
            System.err.println("Navigation error: Failed to locate or load UpdateUserStatusForm.fxml.");
            e.printStackTrace();
        }
    }
}