package com.example.myapp;



import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;

public class ChangePasswordController {

    @FXML private TextField userIdField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button updateButton;
    @FXML private Button clearButton;

    @FXML
    public void initialize() {
        // Mapping button actions
        updateButton.setOnAction(event -> handlePasswordUpdate());
        clearButton.setOnAction(event -> clearFields());
    }

    private void handlePasswordUpdate() {
        String userId = userIdField.getText().trim();
        String newPassword = newPasswordField.getText().trim();
        String confirmPassword = confirmPasswordField.getText().trim();

        // 1. Basic Field Validations
        if (userId.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Check", "All mandatory fields (*) must be filled.");
            return;
        }

        // 2. Client Side Password Match Integrity Check
        if (!newPassword.equals(confirmPassword)) {
            showAlert(Alert.AlertType.ERROR, "Mismatch Check", "New Password and Confirm Password fields do not match!");
            return;
        }

        // 3. Transform password into a secure cryptographic hash before transmission
        String hashedPassword = PasswordUtil.hashPassword(newPassword);

        // Call the PL/SQL database layer procedure
        String procedureSQL = "{CALL change_user_password_procedure(?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(procedureSQL)) {

            if (conn == null) {
                showAlert(Alert.AlertType.ERROR, "Connection Error", "Unable to establish pipeline to Oracle DB.");
                return;
            }

            stmt.setString(1, userId);
            stmt.setString(2, hashedPassword);
            stmt.registerOutParameter(3, Types.VARCHAR);

            stmt.execute();
            String status = stmt.getString(3);

            // 4. Handle Backend Response Codes
            if ("SUCCESS".equals(status)) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Credentials updated secure in database bounds!");
                clearFields();
            } else if ("USER_NOT_FOUND".equals(status)) {
                showAlert(Alert.AlertType.ERROR, "Identity Error", "The User ID '" + userId + "' does not exist in the system.");
            } else {
                showAlert(Alert.AlertType.ERROR, "System Failure", "The database failed to execute password updates.");
            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Transaction Exception", "An internal data layer architecture error occurred.");
            e.printStackTrace();
        }
    }

    private void clearFields() {
        userIdField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}