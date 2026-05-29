package com.example.myapp;



import database.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

public class AddAdminController {

    @FXML private TextField userIdField;
    @FXML private TextField userNameField;
    @FXML private TextField contactField;
    @FXML private PasswordField passwordField;
    @FXML private TextField designationField;
    @FXML private ComboBox<String> courtComboBox;
    @FXML private Button registerButton;
    @FXML private Button clearButton;

    @FXML
    public void initialize() {
        // Dynamic lookup for active Courts to populate the assignment dropdown
        loadAvailableCourts();

        registerButton.setOnAction(event -> registerAdmin());
        clearButton.setOnAction(event -> clearFields());
    }

    private void loadAvailableCourts() {
        String fetchCourtsSQL = "SELECT COURTID, COURTNAME FROM COURT ORDER BY COURTID ASC";
        ObservableList<String> courtOptions = FXCollections.observableArrayList();

        try (Connection conn = DBConnection.connect();
             PreparedStatement stmt = conn.prepareStatement(fetchCourtsSQL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs != null && rs.next()) {
                courtOptions.add(rs.getInt("COURTID") + " - " + rs.getString("COURTNAME"));
            }
            courtComboBox.setItems(courtOptions);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void registerAdmin() {
        String userId = userIdField.getText().trim();
        String userName = userNameField.getText().trim();
        String contact = contactField.getText().trim();
        String plainPassword = passwordField.getText().trim();
        String designation = designationField.getText().trim();
        String selectedCourtRow = courtComboBox.getValue();

        // Structural validation
        if (userId.isEmpty() || userName.isEmpty() || plainPassword.isEmpty() ||
                designation.isEmpty() || selectedCourtRow == null) {
            showAlert(Alert.AlertType.WARNING, "Validation Check", "All mandatory fields (*) must be populated.");
            return;
        }

        // Extracting numeric ID from selection
        int courtId = Integer.parseInt(selectedCourtRow.split(" - ")[0]);

        // Security hashing
        String hashedPassword = PasswordUtil.hashPassword(plainPassword);

        String procedureSQL = "{CALL add_admin_procedure(?, ?, ?, ?, ?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(procedureSQL)) {

            stmt.setString(1, userId);
            stmt.setString(2, userName);
            stmt.setString(3, contact);
            stmt.setString(4, hashedPassword);
            stmt.setInt(5, courtId);
            stmt.setString(6, designation);
            stmt.registerOutParameter(7, Types.VARCHAR);

            stmt.execute();
            String status = stmt.getString(7);

            if ("SUCCESS".equals(status)) {
                showAlert(Alert.AlertType.INFORMATION, "Account Created", "Admin account for " + userName + " initialized successfully!");
                clearFields();
            } else if ("USER_ALREADY_EXISTS".equals(status)) {
                showAlert(Alert.AlertType.ERROR, "Identity Conflict", "User ID already exists in the system.");
            } else {
                showAlert(Alert.AlertType.ERROR, "System Error", "Database failed to process the request.");
            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Exception", "Connectivity or Transaction error occurred.");
            e.printStackTrace();
        }
    }

    private void clearFields() {
        userIdField.clear();
        userNameField.clear();
        contactField.clear();
        passwordField.clear();
        designationField.clear();
        courtComboBox.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
