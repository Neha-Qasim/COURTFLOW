package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Types;

public class LoginController {

    @FXML private TextField IDField;
    @FXML private PasswordField PasswordField;
    @FXML private Button LoginButton;

    @FXML
    public void initialize() {
        LoginButton.setOnAction(event -> login());
    }

    private void login() {
        String id = IDField.getText().trim();
        String enteredPassword = PasswordField.getText().trim();

        if (id.isEmpty() || enteredPassword.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please enter both User ID and Password.");
            return;
        }

        try (Connection connection = DBConnection.connect()) {
            // Naya SQL string 5 parameters ke sath
            String sql = "{CALL login(?, ?, ?, ?, ?)}";
            try (CallableStatement callableStatement = connection.prepareCall(sql)) {

                callableStatement.setString(1, id);
                callableStatement.registerOutParameter(2, Types.VARCHAR);
                callableStatement.registerOutParameter(3, Types.VARCHAR);
                callableStatement.registerOutParameter(4, Types.VARCHAR);
                callableStatement.registerOutParameter(5, Types.VARCHAR); // Status parameter

                callableStatement.execute();

                String storedHash = callableStatement.getString(2);
                String role = callableStatement.getString(3);
                String fullName = callableStatement.getString(4);
                String status = callableStatement.getString(5); // Status get karein

                // Step 1: Check if user exists and password matches
                if (role == null || role.equals("FAILED") || storedHash == null ||
                        !PasswordUtil.checkPassword(enteredPassword, storedHash)) {

                    showAlert(Alert.AlertType.ERROR, "Authentication Failed", "Invalid User ID or Password.");
                }
                // Step 2: Check if account is ACTIVE
                else if (status != null && status.equalsIgnoreCase("Inactive")) {
                    showAlert(Alert.AlertType.ERROR, "Account Inactive",
                            "The account for " + fullName + " is currently Inactive.\nContact IT Admin for further details.");
                    System.out.println("Login Blocked: User " + id + " is inactive.");
                }
                // Step 3: All clear, proceed to routing
                else {
                    System.out.println("Login Successful. Role: " + role + " | Status: " + status);

                    if (role.equalsIgnoreCase("IT ADMIN")) {
                        switchToITAdminDashboard(fullName);
                    }
                    else if (role.equalsIgnoreCase("STENOGRAPHER")) {
                        switchToStenoDashboard(fullName);
                    }
                    else if (role.equalsIgnoreCase("ADMIN")){
                        switchToAdminDashboard(fullName);

                    }
                    else {
                        showAlert(Alert.AlertType.INFORMATION, "Access Granted", "Welcome " + fullName + " (" + role + ").");
                    }
                }
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "System Error", "An error occurred during authentication.");
            e.printStackTrace();
        }
    }

    private void switchToITAdminDashboard(String userName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("ITAdminDashboard.fxml"));
            Parent root = loader.load();

            ITAdminDashboardController dashboard = loader.getController();
            dashboard.setUserData(userName);

            Stage stage = (Stage) LoginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
            stage.show();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", "Failed to load the IT Admin dashboard component.");
            e.printStackTrace();
        }
    }

    /**
     * NEW: Dynamically routes the logged-in user onto the Stenographer operational workspace.
     */
    private void switchToStenoDashboard(String userName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("StenographerDashboard.fxml"));
            Parent root = loader.load();

            // Injecting live session profile context data inside Steno Controller
            StenographerDashboardController stenoDashboard = loader.getController();
            stenoDashboard.setStenoData(userName);

            Stage stage = (Stage) LoginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
            stage.show();
            System.out.println("Navigation successful: Redirected session context to Stenographer Workspace.");
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", "Failed to load the Stenographer dashboard component.");
            e.printStackTrace();
        }
    }
    private void switchToAdminDashboard(String userName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("AdminDashboard.fxml"));
            Parent root = loader.load();

            // Injecting live session profile context data inside Court Admin Controller
            AdminDashboardController adminDashboard = loader.getController();
            adminDashboard.setAdminData(userName);

            Stage stage = (Stage) LoginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
            stage.show();
            System.out.println("Navigation successful: Redirected session context to Court Admin Workspace.");
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", "Failed to load the Court Admin dashboard component.");
            e.printStackTrace();
        }
    }


    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}