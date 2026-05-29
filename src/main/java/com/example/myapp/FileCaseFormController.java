package com.example.myapp;

import database.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class FileCaseFormController implements Initializable {

    @FXML private TextField txtCaseTitle;
    @FXML private ComboBox<String> cmbCaseType;
    @FXML private ComboBox<String> courtComboBox; // Naya Dropdown
    @FXML private DatePicker dpFilingDate;
    @FXML private TextArea txtDescription;
    @FXML private TextField txtPlaintiffID;
    @FXML private TextField txtDefendantID;
    @FXML private Button btnSubmit;
    @FXML private Button btnClear;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        dpFilingDate.setValue(LocalDate.now());

        // 🌟 Populating the courts exactly like your AddJudgeController
        loadCourtsIntoComboBox();
        loadCaseTypes();

        btnSubmit.setOnAction(this::handleCaseRegistration);
        btnClear.setOnAction(event -> clearFields());
    }

    private void loadCourtsIntoComboBox() {
        ObservableList<String> courtNames = FXCollections.observableArrayList();
        String query = "SELECT courtname FROM COURT ORDER BY courtname ASC";
        try (Connection conn = DBConnection.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                courtNames.add(rs.getString("courtname"));
            }
            courtComboBox.setItems(courtNames);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadCaseTypes() {
        String query = "SELECT CaseTypeID, TypeName FROM CASE_TYPE ORDER BY CaseTypeID ASC";
        ObservableList<String> types = FXCollections.observableArrayList();
        try (Connection conn = DBConnection.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                types.add(rs.getInt("CaseTypeID") + " - " + rs.getString("TypeName"));
            }
            cmbCaseType.setItems(types);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleCaseRegistration(ActionEvent event) {
        String title = txtCaseTitle.getText().trim();
        String selectedType = cmbCaseType.getValue();
        String selectedCourt = courtComboBox.getValue();
        LocalDate filingDate = dpFilingDate.getValue();
        String plaintiffIdRaw = txtPlaintiffID.getText().trim();
        String defendantIdRaw = txtDefendantID.getText().trim();

        if (title.isEmpty() || selectedType == null || selectedCourt == null ||
                filingDate == null || plaintiffIdRaw.isEmpty() || defendantIdRaw.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill all mandatory fields (*).");
            return;
        }

        try {
            int caseTypeId = Integer.parseInt(selectedType.split(" - ")[0]);
            int pID = Integer.parseInt(plaintiffIdRaw);
            int dID = Integer.parseInt(defendantIdRaw);

            String procedureSQL = "{CALL file_complete_case(?, ?, ?, ?, ?, ?, ?, ?)}";

            try (Connection conn = DBConnection.connect();
                 CallableStatement stmt = conn.prepareCall(procedureSQL)) {

                stmt.setString(1, title);
                stmt.setInt(2, caseTypeId);
                stmt.setString(3, selectedCourt); // Passing Court Name
                stmt.setDate(4, Date.valueOf(filingDate));
                stmt.setString(5, txtDescription.getText().trim());
                stmt.setInt(6, pID);
                stmt.setInt(7, dID);
                stmt.registerOutParameter(8, Types.INTEGER);

                stmt.execute();
                int resultId = stmt.getInt(8);

                if (resultId > 0) {
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Case Filed Successfully! ID: " + resultId);
                    clearFields();
                } else if (resultId == -2) {
                    showAlert(Alert.AlertType.ERROR, "Error", "Selected Court not found in database.");
                } else {
                    showAlert(Alert.AlertType.ERROR, "Error", "Failed to file the case.");
                }
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Numerical IDs required for Plaintiff and Defendant.");
        }
    }

    private void clearFields() {
        txtCaseTitle.clear();
        cmbCaseType.getSelectionModel().clearSelection();
        courtComboBox.getSelectionModel().clearSelection();
        txtPlaintiffID.clear();
        txtDefendantID.clear();
        txtDescription.clear();
        dpFilingDate.setValue(LocalDate.now());
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}