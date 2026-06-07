package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class PetitionFormController {
    @FXML private TextField txtCaseId, txtSuitType, txtStenoId, txtPlaintiffId;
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
            String query = "SELECT PARTY_ID FROM CASE_PARTY WHERE CASE_ID = ? AND ROLE = 'Plaintiff'";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, Integer.parseInt(txtCaseId.getText().trim()));
                try (ResultSet rs = pstmt.executeQuery()) {
                    txtPlaintiffId.setText(rs.next() ? String.valueOf(rs.getInt("PARTY_ID")) : "No Plaintiff Linked");
                }
            }
        } catch (Exception ex) { txtPlaintiffId.setText("Invalid Case Query"); }
    }

    @FXML
    public void clearFields() {
        txtCaseId.clear(); txtSuitType.clear();
        txtStenoId.clear(); txtPlaintiffId.clear(); txtDescription.clear();
    }

    private void executeFilingTransaction() {
        // Pre-validation
        if (txtCaseId.getText().isEmpty() || txtStenoId.getText().isEmpty() ||
                txtSuitType.getText().isEmpty() || txtDescription.getText().isEmpty()) {
            displayAlert("Input Required", "Please fill in all fields marked with *.", Alert.AlertType.WARNING);
            return;
        }

        String dml = "{call add_petition_record(?, ?, ?, ?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(dml)) {

            stmt.setInt(1, Integer.parseInt(txtCaseId.getText().trim()));
            stmt.setString(2, txtStenoId.getText().trim());
            stmt.setString(3, txtSuitType.getText().trim());
            stmt.setString(4, txtDescription.getText().trim());
            stmt.setInt(5, Integer.parseInt(txtPlaintiffId.getText().trim()));
            stmt.registerOutParameter(6, java.sql.Types.NUMERIC);

            stmt.execute();

            long generatedId = stmt.getLong(6);
            displayAlert("Success", "Petition Filed Successfully.\nDocument ID: " + generatedId, Alert.AlertType.INFORMATION);
            clearFields();

        } catch (SQLException ex) {
            // Map custom Oracle errors to friendly messages
            if (ex.getErrorCode() == 20101) {
                displayAlert("Filing Denied", "Action rejected: The case status does not allow this petition.", Alert.AlertType.ERROR);
            } else {
                displayAlert("Database Error", "An error occurred while communicating with the server.", Alert.AlertType.ERROR);
            }
        } catch (Exception ex) {
            displayAlert("Error", "Please check your data format.", Alert.AlertType.ERROR);
        }
    }

    private void displayAlert(String h, String c, Alert.AlertType t) {
        Alert a = new Alert(t);
        a.setTitle(h);
        a.setHeaderText(null);
        a.setContentText(c);
        DialogPane pane = a.getDialogPane();
        pane.setStyle("-fx-background-color: #f8fcf5; -fx-border-color: #2e7d32; -fx-border-width: 2px;");
        a.showAndWait();
    }
}