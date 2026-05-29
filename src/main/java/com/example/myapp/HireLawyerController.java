package com.example.myapp;

import database.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ResourceBundle;

public class HireLawyerController implements Initializable {

    @FXML private TextField txtCaseID;
    @FXML private TextField txtLicenseNo;
    @FXML private ComboBox<String> cmbRepresentationSide;
    @FXML private Button btnSubmit;
    @FXML private Button btnClear;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        ObservableList<String> options = FXCollections.observableArrayList("Plaintiff", "Defendant");
        cmbRepresentationSide.setItems(options);

        btnSubmit.setOnAction(this::handleHireLawyerTransaction);
        btnClear.setOnAction(event -> clearInputFields());
    }

    @FXML
    private void handleHireLawyerTransaction(ActionEvent event) {
        String caseIdRaw = txtCaseID.getText().trim();
        String licenseNo = txtLicenseNo.getText().trim();
        String representationSide = cmbRepresentationSide.getValue();

        if (caseIdRaw.isEmpty() || licenseNo.isEmpty() || representationSide == null) {
            displaySystemAlert(Alert.AlertType.WARNING, "Validation Failure", "All assignment input fields are mandatory configuration targets.");
            return;
        }

        int caseId;
        try {
            caseId = Integer.parseInt(caseIdRaw);
        } catch (NumberFormatException e) {
            displaySystemAlert(Alert.AlertType.ERROR, "Formatting Error", "Case Identifier must evaluate to a valid internal integer.");
            return;
        }

        String sqlProcedure = "{CALL assign_case_lawyer(?, ?, ?, ?)}";

        try (Connection connection = DBConnection.connect();
             CallableStatement callableStatement = connection.prepareCall(sqlProcedure)) {

            callableStatement.setInt(1, caseId);
            callableStatement.setString(2, licenseNo);
            callableStatement.setString(3, representationSide);
            callableStatement.registerOutParameter(4, Types.VARCHAR);

            callableStatement.execute();
            String returnStatus = callableStatement.getString(4);

            switch (returnStatus) {
                case "SUCCESS":
                    displaySystemAlert(Alert.AlertType.INFORMATION, "Transaction Confirmed", "Lawyer hired and mapped successfully to the case instance.");
                    clearInputFields();
                    break;
                case "CASE_NOT_FOUND":
                    displaySystemAlert(Alert.AlertType.ERROR, "Execution Failure", "The target Case ID does not exist in the relational registry.");
                    break;
                case "LAWYER_NOT_FOUND":
                    displaySystemAlert(Alert.AlertType.ERROR, "Execution Failure", "The input Lawyer License Number could not be verified.");
                    break;
                case "ALREADY_ASSIGNED":
                    displaySystemAlert(Alert.AlertType.WARNING, "Unique Constraint Defect", "This legal professional is already allocated to this particular case entry.");
                    break;
                default:
                    displaySystemAlert(Alert.AlertType.ERROR, "Database Exception", "Relational database rules rejected the current dataset execution.");
                    break;
            }

        } catch (SQLException e) {
            displaySystemAlert(Alert.AlertType.ERROR, "System Interruption", "Relational database driver connection could not be established.");
            e.printStackTrace();
        }
    }

    private void clearInputFields() {
        txtCaseID.clear();
        txtLicenseNo.clear();
        cmbRepresentationSide.getSelectionModel().clearSelection();
    }

    private void displaySystemAlert(Alert.AlertType type, String title, String context) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(context);
        alert.showAndWait();
    }
}