package com.example.myapp;



import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.Region;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Optional;

public class UpdateUserStatusController {

    @FXML private TextField userIdField;
    @FXML private Button processButton;
    @FXML private Button clearButton;

    @FXML
    public void initialize() {
        processButton.setOnAction(event -> handleStatusToggleFlow());
        clearButton.setOnAction(event -> userIdField.clear());
    }

    private void handleStatusToggleFlow() {
        String userId = userIdField.getText().trim();

        if (userId.isEmpty()) {
            showSimpleAlert(Alert.AlertType.WARNING, "Input Required", "Please provide a valid User ID.");
            return;
        }

        String sqlProcedure = "{CALL manage_user_status_procedure(?, ?, ?, ?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(sqlProcedure)) {

            if (conn == null) {
                showSimpleAlert(Alert.AlertType.ERROR, "Database Error", "No database pipeline context found.");
                return;
            }

            // --- PHASE 1: Fetch Current Status and Profile Metadata ---
            stmt.setString(1, userId);
            stmt.setString(2, "FETCH");
            stmt.registerOutParameter(3, Types.VARCHAR); // User Name
            stmt.registerOutParameter(4, Types.VARCHAR); // Role
            stmt.registerOutParameter(5, Types.VARCHAR); // Current Status
            stmt.registerOutParameter(6, Types.VARCHAR); // Result Status Execution Code

            stmt.execute();

            String result = stmt.getString(6);

            if ("USER_NOT_FOUND".equals(result)) {
                showSimpleAlert(Alert.AlertType.ERROR, "Not Found", "The User ID '" + userId + "' does not exist.");
                return;
            } else if ("ERROR".equals(result)) {
                showSimpleAlert(Alert.AlertType.ERROR, "Database Exception", "Internal DB error during execution flow.");
                return;
            }

            String userName = stmt.getString(3);
            String role = stmt.getString(4);
            String currentStatus = stmt.getString(5); // Active or Inactive

            // --- PHASE 2: Trigger Warning Window (Confirmation Dialog) ---
            // --- PHASE 2: Trigger Warning Window (Confirmation Dialog) ---
            String targetAction = currentStatus.equalsIgnoreCase("Active") ? "deactivate" : "activate";

            Alert confirmationWindow = new Alert(Alert.AlertType.CONFIRMATION);
            confirmationWindow.setTitle("Warning: Change Status Context");
            confirmationWindow.setHeaderText("Account Status Modification");

            // Format dynamic message string
            String warningMessage = String.format("The %s %s is currently %s. Do you want to %s the account?",
                    role, userName, currentStatus, targetAction);
            confirmationWindow.setContentText(warningMessage);

            // FIX: Explicitly forcing DialogPane to expand size and wrapping text bounds safely
            confirmationWindow.getDialogPane().setMinWidth(550.0); // Expands width horizontally
            confirmationWindow.getDialogPane().setMinHeight(Region.USE_PREF_SIZE); // Allows clean auto-wrap height adjustment

            // Capture Button choice context
            Optional<ButtonType> clickChoice = confirmationWindow.showAndWait();

            if (clickChoice.isPresent() && clickChoice.get() == ButtonType.OK) {
                // --- PHASE 3: Admin Confirmed, Push Toggle to Oracle ---
                try (CallableStatement updateStmt = conn.prepareCall(sqlProcedure)) {
                    updateStmt.setString(1, userId);
                    updateStmt.setString(2, "TOGGLE");
                    updateStmt.registerOutParameter(3, Types.VARCHAR);
                    updateStmt.registerOutParameter(4, Types.VARCHAR);
                    updateStmt.registerOutParameter(5, Types.VARCHAR);
                    updateStmt.registerOutParameter(6, Types.VARCHAR);

                    updateStmt.execute();
                    String updateResult = updateStmt.getString(6);

                    if (updateResult.startsWith("UPDATED_TO")) {
                        showSimpleAlert(Alert.AlertType.INFORMATION, "Success", "Account records changed successfully in the system context.");
                        userIdField.clear();
                    } else {
                        showSimpleAlert(Alert.AlertType.ERROR, "Action Failed", "Failed to permanently apply operational updates.");
                    }
                }
            } else {
                System.out.println("Status alteration transaction cancelled by operational IT Admin.");
            }

        } catch (SQLException e) {
            showSimpleAlert(Alert.AlertType.ERROR, "System Error", "An infrastructure connection exception occurred.");
            e.printStackTrace();
        }
    }

    private void showSimpleAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
