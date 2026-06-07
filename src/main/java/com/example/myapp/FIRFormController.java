package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class FIRFormController {
    @FXML private TextField txtCaseId, txtPoliceStation, txtCrimeType, txtChargeType, txtStenoId, txtDefendantId;
    @FXML private TextArea txtDescription;
    @FXML private Button btnSubmit;

    @FXML
    public void initialize() {
        txtCaseId.setOnAction(e -> verifyCaseAndFetchParties());
        btnSubmit.setOnAction(e -> executeFilingTransaction());
    }

    private void verifyCaseAndFetchParties() {
        try (Connection conn = DBConnection.connect()) {
            if (txtCaseId.getText().isEmpty()) return;
            String query = "SELECT PARTY_ID FROM CASE_PARTY WHERE CASE_ID = ? AND ROLE = 'Defendant'";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, Integer.parseInt(txtCaseId.getText().trim()));
                try (ResultSet rs = pstmt.executeQuery()) {
                    txtDefendantId.setText(rs.next() ? String.valueOf(rs.getInt("PARTY_ID")) : "No Defendant Linked");
                }
            }
        } catch (Exception ex) { txtDefendantId.setText("Invalid Case Query"); }
    }

    @FXML
    public void clearFields() {
        txtCaseId.clear(); txtStenoId.clear(); txtDefendantId.clear();
        txtPoliceStation.clear(); txtCrimeType.clear(); txtChargeType.clear();
        txtDescription.clear();
    }

    private void executeFilingTransaction() {
        // 1. Mandatory Field Validation
        if (txtCaseId.getText().isEmpty() || txtStenoId.getText().isEmpty() ||
                txtPoliceStation.getText().isEmpty() || txtDescription.getText().isEmpty()) {
            displayAlert("Input Required", "Please fill in all fields marked with *.", Alert.AlertType.WARNING);
            return;
        }

        String dml = "{call add_fir_record(?, ?, ?, ?, ?, ?, ?, ?)}";
        try (Connection conn = DBConnection.connect(); CallableStatement stmt = conn.prepareCall(dml)) {
            stmt.setInt(1, Integer.parseInt(txtCaseId.getText().trim()));
            stmt.setString(2, txtStenoId.getText().trim());
            stmt.setString(3, txtPoliceStation.getText().trim());
            stmt.setString(4, txtCrimeType.getText().trim());
            stmt.setString(5, txtDescription.getText().trim());
            stmt.setInt(6, Integer.parseInt(txtDefendantId.getText().trim()));
            stmt.setString(7, txtChargeType.getText().trim());
            stmt.registerOutParameter(8, Types.NUMERIC);
            stmt.execute();

            long generatedId = stmt.getLong(8);
            displayAlert("Success", "FIR Filed Successfully.\nDocument ID: " + generatedId, Alert.AlertType.INFORMATION);
            clearFields();
        } catch (SQLException ex) {
            // 2. Human-Readable Error Mapping
            if (ex.getErrorCode() == 20101) {
                displayAlert("Filing Denied", "Action rejected: Case is not a Criminal matter.", Alert.AlertType.ERROR);
            } else {
                displayAlert("Database Error", "Unable to save record: " + ex.getMessage(), Alert.AlertType.ERROR);
            }
        } catch (Exception ex) {
            displayAlert("Error", "Invalid input: Please check your data format.", Alert.AlertType.ERROR);
        }
    }

    private void displayAlert(String h, String c, Alert.AlertType t) {
        Alert a = new Alert(t);
        a.setTitle(h);
        a.setHeaderText(null);
        a.setContentText(c);
        // Custom styling for the popup
        DialogPane pane = a.getDialogPane();
        pane.setStyle("-fx-background-color: #f8fcf5; -fx-border-color: #2e7d32; -fx-border-width: 2px;");
        a.showAndWait();
    }
}