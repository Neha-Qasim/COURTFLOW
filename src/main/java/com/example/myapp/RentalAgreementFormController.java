package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class RentalAgreementFormController {
    @FXML private TextField txtCaseId, txtMonthlyRent, txtAddress, txtStenoId, txtPlaintiffId, txtDefendantId;
    @FXML private DatePicker dateTenancy;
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
            int targetCase = Integer.parseInt(txtCaseId.getText().trim());

            try (PreparedStatement p1 = conn.prepareStatement("SELECT PARTY_ID FROM CASE_PARTY WHERE CASE_ID=? AND ROLE='Plaintiff'")) {
                p1.setInt(1, targetCase);
                try (ResultSet r1 = p1.executeQuery()) {
                    txtPlaintiffId.setText(r1.next() ? String.valueOf(r1.getInt("PARTY_ID")) : "Missing");
                }
            }
            try (PreparedStatement p2 = conn.prepareStatement("SELECT PARTY_ID FROM CASE_PARTY WHERE CASE_ID=? AND ROLE='Defendant'")) {
                p2.setInt(1, targetCase);
                try (ResultSet r2 = p2.executeQuery()) {
                    txtDefendantId.setText(r2.next() ? String.valueOf(r2.getInt("PARTY_ID")) : "Missing");
                }
            }
        } catch (Exception ex) {
            displayAlert("Database Error", "Could not fetch parties.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    public void clearFields() {
        txtCaseId.clear(); txtMonthlyRent.clear(); txtAddress.clear();
        txtStenoId.clear(); txtPlaintiffId.clear(); txtDefendantId.clear();
        txtDescription.clear(); dateTenancy.setValue(null);
    }

    private void executeFilingTransaction() {
        // Validation
        if (txtCaseId.getText().isEmpty() || txtStenoId.getText().isEmpty() ||
                txtAddress.getText().isEmpty() || dateTenancy.getValue() == null) {
            displayAlert("Input Required", "Please fill in all mandatory (*) fields.", Alert.AlertType.WARNING);
            return;
        }

        String dml = "{call add_rental_agreement_record(?, ?, ?, ?, ?, ?, ?, ?, ?)}";
        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall(dml)) {

            stmt.setInt(1, Integer.parseInt(txtCaseId.getText().trim()));
            stmt.setString(2, txtStenoId.getText().trim());
            stmt.setString(3, txtAddress.getText().trim());
            stmt.setDouble(4, Double.parseDouble(txtMonthlyRent.getText().trim()));
            stmt.setDate(5, Date.valueOf(dateTenancy.getValue()));
            stmt.setString(6, txtDescription.getText().trim());
            stmt.setInt(7, Integer.parseInt(txtPlaintiffId.getText().trim()));
            stmt.setInt(8, Integer.parseInt(txtDefendantId.getText().trim()));
            stmt.registerOutParameter(9, Types.NUMERIC);
            stmt.execute();

            displayAlert("Success", "Rental Agreement Saved.\nID: " + stmt.getLong(9), Alert.AlertType.INFORMATION);
            clearFields();

        } catch (SQLException ex) {
            displayAlert("Filing Denied", "Action rejected by the system. Please verify your data.", Alert.AlertType.ERROR);
        } catch (Exception ex) {
            displayAlert("Input Error", "Please check that all fields contain valid data.", Alert.AlertType.ERROR);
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