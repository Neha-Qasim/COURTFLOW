package com.example.myapp;

import database.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.*;

public class AddJudgeController {

    @FXML private TextField userIdField;
    @FXML private TextField userNameField;
    @FXML private TextField contactField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<String> courtComboBox;
    @FXML private TextField qualificationField;
    @FXML private TextField specializationField;
    @FXML private TextField experienceField;
    @FXML private Button addJudgeButton;

    @FXML
    public void initialize() {
        // Populate the court selection dropdown on view initialization
        loadCourtsIntoComboBox();

        // Bind the action event listener to the registration submit button
        addJudgeButton.setOnAction(event -> registerJudge());
    }

    /**
     * Fetches all active court names from the database and loads them into the ComboBox dropdown.
     */
    private void loadCourtsIntoComboBox() {
        ObservableList<String> courtNames = FXCollections.observableArrayList();
        String query = "SELECT courtname FROM COURT ORDER BY courtname ASC";

        try (Connection connection = DBConnection.connect();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(query)) {

            while (resultSet.next()) {
                courtNames.add(resultSet.getString("courtname"));
            }
            courtComboBox.setItems(courtNames);

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load courts into dropdown.");
            e.printStackTrace();
        }
    }

    /**
     * Validates input fields and executes the stored procedure to insert data into both tables.
     */
    private void registerJudge() {
        String userId = userIdField.getText().trim();
        String userName = userNameField.getText().trim();
        String contact = contactField.getText().trim();
        String plainPassword = passwordField.getText().trim();
        String selectedCourt = courtComboBox.getValue();
        String qualification = qualificationField.getText().trim();
        String specialization = specializationField.getText().trim();
        String experienceRaw = experienceField.getText().trim();

        // Ensure mandatory fields and court selection are not blank
        if (userId.isEmpty() || userName.isEmpty() || plainPassword.isEmpty() ||
                selectedCourt == null || qualification.isEmpty() || specialization.isEmpty() || experienceRaw.isEmpty()) {

            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill in all mandatory fields (*) and select a Court.");
            return;
        }

        // Validate that experience input is a valid integer
        int experience;
        try {
            experience = Integer.parseInt(experienceRaw);
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Experience must be a valid number of years.");
            return;
        }

        // Hash the plain text password using BCrypt utility before database insertion
        String hashedPassword = PasswordUtil.hashPassword(plainPassword);

        String procedureSQL = "{CALL add_judge_procedure(?, ?, ?, ?, ?, ?, ?, ?, ?)}";

        try (Connection connection = DBConnection.connect()) {
            if (connection == null) {
                showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to connect to the database.");
                return;
            }

            try (CallableStatement callableStatement = connection.prepareCall(procedureSQL)) {
                callableStatement.setString(1, userId);
                callableStatement.setString(2, userName);
                callableStatement.setString(3, contact);
                // Passing the secure cryptographic hash instead of plain text
                callableStatement.setString(4, hashedPassword);
                callableStatement.setString(5, selectedCourt);
                callableStatement.setString(6, qualification);
                callableStatement.setString(7, specialization);
                callableStatement.setInt(8, experience);
                callableStatement.registerOutParameter(9, Types.VARCHAR);

                callableStatement.execute();
                String status = callableStatement.getString(9);

                // Process outcomes returned from the database execution
                switch (status) {
                    case "SUCCESS":
                        showAlert(Alert.AlertType.INFORMATION, "Success", "Judge registered successfully in both tables with a secure password!");
                        clearFields();
                        break;
                    case "USER_ALREADY_EXISTS":
                        showAlert(Alert.AlertType.ERROR, "Conflict", "The User ID '" + userId + "' is already taken.");
                        break;
                    case "COURT_NOT_FOUND":
                        showAlert(Alert.AlertType.ERROR, "Error", "Selected court could not be verified.");
                        break;
                    default:
                        showAlert(Alert.AlertType.ERROR, "Failure", "Database failed to process registration.");
                        break;
                }
            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "SQL Exception", "An internal database configuration error occurred.");
            e.printStackTrace();
        }
    }

    /**
     * Clears all input fields and resets choices to blank states.
     */
    private void clearFields() {
        userIdField.clear();
        userNameField.clear();
        contactField.clear();
        passwordField.clear();
        courtComboBox.getSelectionModel().clearSelection();
        qualificationField.clear();
        specializationField.clear();
        experienceField.clear();
    }

    /**
     * Generates standard visual prompt utility alerts for interactive feedback.
     */
    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}