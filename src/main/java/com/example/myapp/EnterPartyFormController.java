package com.example.myapp;

import database.DBConnection;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class EnterPartyFormController implements Initializable {

    @FXML private TextField txtName;
    @FXML private TextField txtCNIC;
    @FXML private TextField txtEmail;
    @FXML private TextField txtAddress;
    @FXML private DatePicker dpDOB;
    @FXML private ComboBox<String> cmbRole;
    @FXML private VBox vboxDefendantFields;
    @FXML private ComboBox<String> cmbAppearance;
    @FXML private Button btnSubmit;
    @FXML private Button btnClear;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        btnSubmit.setOnAction(this::handlePartyRegistration);
        btnClear.setOnAction(this::handleClearForm);
    }

    @FXML
    private void handleRoleSelection(ActionEvent event) {
        String selectedRole = cmbRole.getValue();
        if ("Defendant".equals(selectedRole)) {
            vboxDefendantFields.setVisible(true);
            vboxDefendantFields.setManaged(true);
        } else {
            vboxDefendantFields.setVisible(false);
            vboxDefendantFields.setManaged(false);
            cmbAppearance.setValue(null);
        }
    }

    @FXML
    private void handlePartyRegistration(ActionEvent event) {
        String name = txtName.getText().trim();
        String cnic = txtCNIC.getText().trim();
        String email = txtEmail.getText().trim();
        String address = txtAddress.getText().trim();
        LocalDate dob = dpDOB.getValue();
        String role = cmbRole.getValue();

        // 1. Core Form UI Validations (CNIC removed from mandatory checks)
        if (name.isEmpty() || role == null || dob == null) {
            showAlert(Alert.AlertType.WARNING, "Validation Check", "Please fill in all fields marked with (*).");
            return;
        }

        // Logical Constraint: Either completely empty OR must be exactly 13 numeric digits
        if (!cnic.isEmpty() && !cnic.matches("^[0-9]{13}$")) {
            showAlert(Alert.AlertType.ERROR, "Format Error", "CNIC must be exactly 13 digits without spaces or dashes, or left completely blank.");
            return;
        }

        java.sql.Date sqlDOB = java.sql.Date.valueOf(dob);
        int generatedId = -1;

        // Determine if CNIC should pass as a valid string value or SQL NULL reference
        String finalCnicParam = cnic.isEmpty() ? null : cnic;

        // 2. Route Execution based on specific role procedures
        try (Connection conn = DBConnection.connect()) {
            if (conn == null) {
                showAlert(Alert.AlertType.ERROR, "Database Error", "Unable to initialize data layer connectivity.");
                return;
            }

            if ("Plaintiff".equals(role)) {
                String sql = "{CALL insert_plaintiff_party(?, ?, ?, ?, ?, ?)}";
                try (CallableStatement stmt = conn.prepareCall(sql)) {
                    stmt.setString(1, name);
                    stmt.setString(2, finalCnicParam); // Successfully pushes real data or NULL state
                    stmt.setString(3, email.isEmpty() ? null : email);
                    stmt.setString(4, address.isEmpty() ? null : address);
                    stmt.setDate(5, sqlDOB);
                    stmt.registerOutParameter(6, Types.INTEGER);

                    stmt.execute();
                    generatedId = stmt.getInt(6);
                }
            }
            else if ("Witness".equals(role)) {
                String sql = "{CALL insert_witness_party(?, ?, ?, ?, ?, ?)}";
                try (CallableStatement stmt = conn.prepareCall(sql)) {
                    stmt.setString(1, name);
                    stmt.setString(2, finalCnicParam); // Successfully pushes real data or NULL state
                    stmt.setString(3, email.isEmpty() ? null : email);
                    stmt.setString(4, address.isEmpty() ? null : address);
                    stmt.setDate(5, sqlDOB);
                    stmt.registerOutParameter(6, Types.INTEGER);

                    stmt.execute();
                    generatedId = stmt.getInt(6);
                }
            }
            else if ("Defendant".equals(role)) {
                String appearanceStatus = cmbAppearance.getValue();
                if (appearanceStatus == null) {
                    showAlert(Alert.AlertType.WARNING, "Validation Check", "Please select an Appearance Status for the Defendant.");
                    return;
                }

                String sql = "{CALL insert_defendant_party(?, ?, ?, ?, ?, ?, ?)}";
                try (CallableStatement stmt = conn.prepareCall(sql)) {
                    stmt.setString(1, name);
                    stmt.setString(2, finalCnicParam); // Successfully pushes real data or NULL state
                    stmt.setString(3, email.isEmpty() ? null : email);
                    stmt.setString(4, address.isEmpty() ? null : address);
                    stmt.setDate(5, sqlDOB);
                    stmt.setString(6, appearanceStatus);
                    stmt.registerOutParameter(7, Types.INTEGER);

                    stmt.execute();
                    generatedId = stmt.getInt(7);
                }
            }

            // 3. Output prompt handling post successful transactional commit
            if (generatedId > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Registration Successful",
                        role + " registered securely inside judicial context!\n\nGenerated Party ID: " + generatedId);
                handleClearForm(null);
            } else {
                showAlert(Alert.AlertType.ERROR, "Execution Failure", "The database transaction failed.");
            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Exception", "An internal processing error occurred.");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleClearForm(ActionEvent event) {
        txtName.clear();
        txtCNIC.clear();
        txtEmail.clear();
        txtAddress.clear();
        dpDOB.setValue(null);
        cmbRole.getSelectionModel().clearSelection();
        vboxDefendantFields.setVisible(false);
        vboxDefendantFields.setManaged(false);
        cmbAppearance.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}