package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;

public class AddCourtController {

    @FXML
    private TextField courtNameField;

    @FXML
    private TextField districtField;

    @FXML
    private Button addCourtButton; // Updated to match your Scene Builder fx:id

    @FXML
    public void initialize() {
        // Binding the updated button reference to the procedure execution logic
        addCourtButton.setOnAction(event -> insertCourtViaProcedure());
    }

    /**
     * Calls the database stored procedure to safely insert a new court record.
     */
    private void insertCourtViaProcedure() {
        String courtName = courtNameField.getText().trim();
        String district = districtField.getText().trim();

        if (courtName.isEmpty() || district.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill in all fields.");
            return;
        }

        String procedureSQL = "{CALL add_court(?, ?, ?)}";

        try (Connection connection = DBConnection.connect()) {
            if (connection == null) {
                showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to connect to the database.");
                return;
            }

            try (CallableStatement callableStatement = connection.prepareCall(procedureSQL)) {
                callableStatement.setString(1, courtName);
                callableStatement.setString(2, district);
                callableStatement.registerOutParameter(3, Types.VARCHAR);

                callableStatement.execute();

                String status = callableStatement.getString(3);

                if ("SUCCESS".equals(status)) {
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Court record added successfully!");
                    clearFields();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Failure", "Database procedure failed to insert the record.");
                }
            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "SQL Exception", "An error occurred during procedure execution.");
            e.printStackTrace();
        }
    }

    private void clearFields() {
        courtNameField.clear();
        districtField.clear();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}