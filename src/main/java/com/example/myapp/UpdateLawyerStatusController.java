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

public class UpdateLawyerStatusController {

    @FXML private TextField licenseInputField;
    @FXML private Button proceedButton;
    @FXML private Button clearButton;

    @FXML
    public void initialize() {
        proceedButton.setOnAction(event -> handleStatusPipeline());
        clearButton.setOnAction(event -> licenseInputField.clear());
    }

    private void handleStatusPipeline() {
        String inputLicense = licenseInputField.getText().trim();

        if (inputLicense.isEmpty()) {
            showFormattedAlert(Alert.AlertType.WARNING, "Missing Parameter", "Please supply a valid Lawyer License identifier.");
            return;
        }

        // --- PHASE 1: Retrieve Current State Parameters from DB ---
        String getSql = "{CALL get_lawyer_status_sp(?, ?, ?)}";
        String lawyerName = null;
        String currentStatus = null;

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(getSql)) {

            if (conn == null) {
                showFormattedAlert(Alert.AlertType.ERROR, "System Error", "Database communication infrastructure offline.");
                return;
            }

            stmt.setString(1, inputLicense);
            stmt.registerOutParameter(2, Types.VARCHAR);
            stmt.registerOutParameter(3, Types.VARCHAR);

            stmt.execute();
            lawyerName = stmt.getString(2);
            currentStatus = stmt.getString(3);

        } catch (SQLException e) {
            showFormattedAlert(Alert.AlertType.ERROR, "SQL Fatal Exception", "Error communicating data streams.");
            e.printStackTrace();
            return;
        }

        // Validation mapping check
        if (lawyerName == null || currentStatus == null) {
            showFormattedAlert(Alert.AlertType.ERROR, "Record Not Found",
                    "No advocate profile registry matches the provided identifier: " + inputLicense);
            return;
        }

        // --- PHASE 2: Trigger Status Confirmation Window ---
        String targetAction = currentStatus.equalsIgnoreCase("Active") ? "Inactive" : "Active";
        String displayAction = currentStatus.equalsIgnoreCase("Active") ? "deactivate" : "activate";

        Alert confirmationWindow = new Alert(Alert.AlertType.CONFIRMATION);
        confirmationWindow.setTitle("Warning: Change Status Context");
        confirmationWindow.setHeaderText("Advocate Status Modification");

        // Format localized runtime prompt string text
        String promptText = String.format("The lawyer %s is currently %s. Do you want to %s the account?",
                lawyerName, currentStatus.toLowerCase(), displayAction);
        confirmationWindow.setContentText(promptText);

        // STRETCH FIX: Forcing widths to eliminate string truncation dots (...)
        confirmationWindow.getDialogPane().setMinWidth(550.0);
        confirmationWindow.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        Optional<ButtonType> selectionResult = confirmationWindow.showAndWait();

        // --- PHASE 3: Commit State Transitions to DB ---
        if (selectionResult.isPresent() && selectionResult.get() == ButtonType.OK) {
            String updateSql = "{CALL toggle_lawyer_status_sp(?, ?, ?)}";

            try (Connection conn = DBConnection.connect();
                 CallableStatement updateStmt = conn.prepareCall(updateSql)) {

                updateStmt.setString(1, inputLicense);
                updateStmt.setString(2, targetAction);
                updateStmt.registerOutParameter(3, Types.VARCHAR);

                updateStmt.execute();
                String commitResponse = updateStmt.getString(3);

                if ("SUCCESS".equals(commitResponse)) {
                    showFormattedAlert(Alert.AlertType.INFORMATION, "Success",
                            "Advocate registration index target status modified to: " + targetAction);
                } else {
                    showFormattedAlert(Alert.AlertType.ERROR, "Commit Failure", "Database procedural logic declined transaction block.");
                }

            } catch (SQLException e) {
                showFormattedAlert(Alert.AlertType.ERROR, "Execution Error", "Internal error applying updates data packets.");
                e.printStackTrace();
            }
        }
    }

    private void showFormattedAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.getDialogPane().setMinWidth(480.0);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }
}