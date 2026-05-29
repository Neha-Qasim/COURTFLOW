package com.example.myapp;

import database.DBConnection;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;

public class RegisterLawyerController {

    @FXML private TextField licenseField;
    @FXML private TextField nameField;
    @FXML private ComboBox<String> specializationBox;
    @FXML private TextField firmField;
    @FXML private TextField experienceField;

    @FXML private Button submitButton;
    @FXML private Button resetButton;

    @FXML
    public void initialize() {
        // Populating choice list context constraints
        specializationBox.setItems(FXCollections.observableArrayList("Civil Law", "Criminal Law", "Family Law"));

        submitButton.setOnAction(event -> handleLawyerRegistration());
        resetButton.setOnAction(event -> clearForm());
    }

    private void handleLawyerRegistration() {
        String license = licenseField.getText().trim();
        String name = nameField.getText().trim();
        String specialization = specializationBox.getValue();
        String firm = firmField.getText().trim();
        String expRaw = experienceField.getText().trim();

        // 1. Check for mandatory fields
        if (license.isEmpty() || name.isEmpty() || specialization == null) {
            showCustomAlert(Alert.AlertType.WARNING, "Missing Data Fields", "Please complete License Number, Full Name, and Specialization.");
            return;
        }

        // 2. Application-Level Format Validation (Regex King)
        // Match structure: 3 Letters - 4 Digits - Any Digits (e.g., Pbc-2024-12345)
        String licenseRegex = "^[A-Za-z]{3}-[0-9]{4}-[0-9]+$";
        if (!license.matches(licenseRegex)) {
            showCustomAlert(Alert.AlertType.ERROR, "Invalid License Format",
                    "The license format is non-compliant.\n\nExpected Format: BC-YEAR-SERIAL\nExample: Pbc-2024-12345 or Sbc-2023-9876");
            return;
        }

        // 3. Experience digit assessment
        int experience = 0;
        if (!expRaw.isEmpty()) {
            try {
                experience = Integer.parseInt(expRaw);
                if (experience < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                showCustomAlert(Alert.AlertType.ERROR, "Data Entry Exception", "Years of practice field must contain a positive numeric value.");
                return;
            }
        }

        // 4. Fire Stored Procedure Pipeline
        String sqlProcedure = "{CALL register_lawyer_sp(?, ?, ?, ?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(sqlProcedure)) {

            if (conn == null) {
                showCustomAlert(Alert.AlertType.ERROR, "System Failure", "Database instance connection context is unavailable.");
                return;
            }

            stmt.setString(1, license);
            stmt.setString(2, name);
            stmt.setString(3, specialization);
            stmt.setString(4, firm.isEmpty() ? null : firm);
            stmt.setInt(5, experience);
            stmt.registerOutParameter(6, Types.VARCHAR);

            stmt.execute();
            String statusResponse = stmt.getString(6);

            // 5. Handling Oracle Procedural response codes
            if ("SUCCESS".equals(statusResponse)) {
                showCustomAlert(Alert.AlertType.INFORMATION, "Success", "Advocate records registered successfully under primary key sequence ID: " + license);
                clearForm();
            } else if ("DUPLICATE_LICENSE".equals(statusResponse)) {
                showCustomAlert(Alert.AlertType.ERROR, "Integrity Violation", "The License Number '" + license + "' is already mapped to another practitioner system-wide.");
            } else if ("INVALID_DATA_OR_FORMAT".equals(statusResponse)) {
                showCustomAlert(Alert.AlertType.ERROR, "Database Constraint Refusal", "Database parsing rejected data elements format bounds check.");
            } else {
                showCustomAlert(Alert.AlertType.ERROR, "Server Error", "An unhandled transaction pipeline anomaly occurred.");
            }

        } catch (SQLException e) {
            showCustomAlert(Alert.AlertType.ERROR, "Critical SQL Exception", "Database engine threw an operational error exception stream.");
            e.printStackTrace();
        }
    }

    private void clearForm() {
        licenseField.clear();
        nameField.clear();
        specializationBox.setValue(null);
        firmField.clear();
        experienceField.clear();
    }

    private void showCustomAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Safety fix for message string sizing visibility constraints
        alert.getDialogPane().setMinWidth(480.0);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        alert.showAndWait();
    }
}