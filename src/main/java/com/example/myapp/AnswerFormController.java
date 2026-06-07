package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class AnswerFormController {
    @FXML private TextField txtCaseId, txtTitle, txtCounterClaim, txtCounterAmount, txtStenoId, txtDefendantId;
    @FXML private TextArea txtGrounds;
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
        txtCaseId.clear(); txtTitle.clear(); txtCounterClaim.clear();
        txtCounterAmount.clear(); txtStenoId.clear(); txtDefendantId.clear();
        txtGrounds.clear();
    }

    private void executeFilingTransaction() {
        // Pre-validation for mandatory fields
        if (txtCaseId.getText().isEmpty() || txtStenoId.getText().isEmpty() ||
                txtTitle.getText().isEmpty() || txtGrounds.getText().isEmpty()) {
            displayAlert("Input Required", "Please fill in all fields marked with *.", Alert.AlertType.WARNING);
            return;
        }

        String dmlProcedure = "{call add_answer_record(?, ?, ?, ?, ?, ?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(dmlProcedure)) {

            stmt.setInt(1, Integer.parseInt(txtCaseId.getText().trim()));
            stmt.setString(2, txtStenoId.getText().trim());
            stmt.setString(3, txtTitle.getText().trim());
            stmt.setString(4, txtGrounds.getText().trim());
            stmt.setString(5, txtCounterClaim.getText().trim());
            stmt.setDouble(6, txtCounterAmount.getText().isEmpty() ? 0.0 : Double.parseDouble(txtCounterAmount.getText()));
            stmt.setInt(7, Integer.parseInt(txtDefendantId.getText().trim()));
            stmt.registerOutParameter(8, java.sql.Types.NUMERIC);

            stmt.execute();

            long generatedId = stmt.getLong(8);
            displayAlert("Success", "Answer Filed Successfully.\nDocument ID: " + generatedId, Alert.AlertType.INFORMATION);
            clearFields();

        } catch (SQLException ex) {
            // Map custom Oracle errors to friendly messages
            if (ex.getErrorCode() == 20101) {
                displayAlert("Filing Denied", "Action rejected: Case is not in the correct state for this pleading.", Alert.AlertType.ERROR);
            } else {
                displayAlert("Database Error", "An error occurred while saving to the database.", Alert.AlertType.ERROR);
            }
        } catch (Exception ex) {
            displayAlert("Input Error", "Please ensure all numeric fields are valid.", Alert.AlertType.ERROR);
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