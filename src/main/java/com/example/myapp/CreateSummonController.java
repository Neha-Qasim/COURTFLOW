package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;
import java.time.LocalDate;

public class CreateSummonController {
    @FXML private TextField txtJudgeId;
    @FXML private TextArea txtReason;
    @FXML private ComboBox<IDPair> cmbDefendant, cmbRoster;
    @FXML private ComboBox<String> cmbDelivery; // Added Delivery ComboBox

    private String currentJudgeId;

    // Helper class to store ID and Label together
    private static class IDPair {
        int id;
        String label;
        IDPair(int id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return id + " - " + label; }
    }

    public void setJudgeId(String id) {
        this.currentJudgeId = id;
        if (txtJudgeId != null) txtJudgeId.setText(id);
    }

    @FXML
    public void initialize() {
        // Populate delivery options
        cmbDelivery.getItems().addAll("Courier", "Bailiff", "Registered Post", "Personal Service");
        loadComboBoxes();
    }

    private void loadComboBoxes() {
        cmbDefendant.getItems().clear();
        cmbRoster.getItems().clear();

        // 1. Fetch Defendants (Using JOIN as discussed)
        String defSql = "SELECT D.DEFENDANT_ID, P.PARTYNAME FROM DEFENDANT D " +
                "JOIN PARTY P ON D.DEFENDANT_ID = P.PARTY_ID";
        try (Connection conn = DBConnection.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(defSql)) {
            while (rs.next()) {
                cmbDefendant.getItems().add(new IDPair(rs.getInt("DEFENDANT_ID"), rs.getString("PARTYNAME")));
            }
        } catch (SQLException e) { showError("Database Error", "Defendants: " + e.getMessage()); }

        // 2. Fetch Roster
        String rostSql = "SELECT ROSTER_ID, ROSTERDATE FROM ROSTER";
        try (Connection conn = DBConnection.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(rostSql)) {
            while (rs.next()) {
                cmbRoster.getItems().add(new IDPair(rs.getInt("ROSTER_ID"), rs.getString("ROSTERDATE")));
            }
        } catch (SQLException e) { showError("Database Error", "Roster: " + e.getMessage()); }
    }

    @FXML
    private void handleIssueSummon() {
        // Validation check
        if (cmbDefendant.getValue() == null || cmbRoster.getValue() == null ||
                cmbDelivery.getValue() == null || txtReason.getText().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing Information");
            alert.setContentText("Please select all fields, including the Delivery Method.");
            alert.showAndWait();
            return;
        }

        try {
            int defendantId = cmbDefendant.getValue().id;
            int rosterId = cmbRoster.getValue().id;
            String deliveryMethod = cmbDelivery.getValue();

            String sql = "{call PROC_ISSUE_SUMMON(?, ?, ?, ?, ?, ?, ?, ?)}";
            try (Connection conn = DBConnection.connect();
                 CallableStatement cstmt = conn.prepareCall(sql)) {

                cstmt.setString(1, currentJudgeId);
                cstmt.setInt(2, defendantId);
                cstmt.setInt(3, rosterId);
                cstmt.setDate(4, Date.valueOf(LocalDate.now()));
                cstmt.setString(5, deliveryMethod);
                cstmt.setNull(6, java.sql.Types.DATE);
                cstmt.setString(7, txtReason.getText());
                cstmt.setString(8, "New Summon Issued");

                cstmt.execute();

                Alert success = new Alert(Alert.AlertType.INFORMATION);
                success.setTitle("Success");
                success.setContentText("Summon Issued Successfully.");
                success.showAndWait();
                clearFields();
            }
        } catch (SQLException e) {
            showError("Database Error", e.getMessage());
        }
    }

    private void clearFields() {
        cmbDefendant.getSelectionModel().clearSelection();
        cmbRoster.getSelectionModel().clearSelection();
        cmbDelivery.getSelectionModel().clearSelection();
        txtReason.clear();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}