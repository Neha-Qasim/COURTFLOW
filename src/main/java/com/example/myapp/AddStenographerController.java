package com.example.myapp;

import database.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

public class AddStenographerController {

    @FXML private TextField userIdField;
    @FXML private TextField userNameField;
    @FXML private TextField contactField;
    @FXML private PasswordField passwordField;
    @FXML private DatePicker assignedDatePicker;
    @FXML private ComboBox<String> skillComboBox;
    @FXML private Button addSkillButton;
    @FXML private ListView<String> selectedSkillsListView;
    @FXML private Button registerButton;
    @FXML private Button clearButton;

    // Injected newly added Court Dropdown component
    @FXML private ComboBox<String> courtComboBox;

    private final ObservableList<String> selectedSkills = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // 1. Populate Skills Dropdown
        ObservableList<String> skillsList = FXCollections.observableArrayList(
                "Shorthand Writing (Pitman)",
                "Shorthand Writing (Gregg)",
                "High-Speed Realtime Audio Transcription",
                "Legal Machine Shorthand (Stenotype)",
                "Verbatim Court Reporting",
                "Legal Terminology Documentation",
                "Digital Court Audio Logging"
        );
        skillComboBox.setItems(skillsList);

        // 2. Bind ListView to multi-valued attribute tracker
        selectedSkillsListView.setItems(selectedSkills);

        // 3. NEW: Load Active Courts from Oracle Database into ComboBox dynamically
        loadAvailableCourts();

        // 4. Map UI actions
        addSkillButton.setOnAction(event -> handleAddSkillToList());
        registerButton.setOnAction(event -> registerStenographer());
        clearButton.setOnAction(event -> clearFields());
    }

    /**
     * Connects to Oracle DB, fetches existing courts, and builds selection nodes.
     */
    private void loadAvailableCourts() {
        // Aapke naming convention ke mutabiq columns select ho rahe hain (remove underscores checks applied)
        String fetchCourtsSQL = "SELECT COURTID, COURTNAME FROM COURT ORDER BY COURTID ASC";
        ObservableList<String> courtOptions = FXCollections.observableArrayList();

        try (Connection conn = DBConnection.connect();
             PreparedStatement stmt = conn.prepareStatement(fetchCourtsSQL);
             ResultSet rs = stmt.executeQuery()) {

            if (conn == null) {
                System.err.println("Failed to fetch courts: Data connection is null.");
                return;
            }

            while (rs.next()) {
                int id = rs.getInt("COURTID");
                String name = rs.getString("COURTNAME");
                // Store in format: "101 - Session Court East"
                courtOptions.add(id + " - " + name);
            }

            courtComboBox.setItems(courtOptions);

        } catch (SQLException e) {
            System.err.println("Error while streaming courts context lookup into UI layer.");
            e.printStackTrace();
        }
    }

    private void handleAddSkillToList() {
        String chosenSkill = skillComboBox.getValue();
        if (chosenSkill == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Rule", "Please select a skill from the dropdown first.");
            return;
        }

        if (selectedSkills.contains(chosenSkill)) {
            showAlert(Alert.AlertType.WARNING, "Constraint Check", "This skill is already assigned to the list.");
        } else {
            selectedSkills.add(chosenSkill);
        }
    }

    /**
     * Parses inputs, extracts ID configurations, and triggers the transaction blocks.
     */
    private void registerStenographer() {
        String userId = userIdField.getText().trim();
        String userName = userNameField.getText().trim();
        String contact = contactField.getText().trim();
        String plainPassword = passwordField.getText().trim();
        LocalDate assignedDate = assignedDatePicker.getValue();
        String selectedCourtRow = courtComboBox.getValue();

        // 1. Expanded Validation Check to include Mandatory Court Allocation
        if (userId.isEmpty() || userName.isEmpty() || plainPassword.isEmpty() ||
                assignedDate == null || selectedSkills.isEmpty() || selectedCourtRow == null) {

            showAlert(Alert.AlertType.WARNING, "Validation Check",
                    "Please fill in all fields (*), assign a Court, and ensure at least one skill is added.");
            return;
        }

        // 2. Extract numeric Court ID from the selection string (e.g., "101 - Session Court" -> 101)
        int courtId;
        try {
            String idPart = selectedCourtRow.split(" - ")[0];
            courtId = Integer.parseInt(idPart);
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Parsing Error", "Invalid Court format detected.");
            return;
        }

        // 3. Cryptographic Security Hashing Execution
        String hashedPassword = PasswordUtil.hashPassword(plainPassword);
        java.sql.Date sqlAssignedDate = java.sql.Date.valueOf(assignedDate);

        // Updated SQL to incorporate the 6 parameters + 1 out parameter structure of the updated procedure
        String masterProcedureSQL = "{CALL add_stenographer_procedure(?, ?, ?, ?, ?, ?, ?)}";
        String nestedSkillSQL = "{CALL add_stenographer_skill_procedure(?, ?)}";

        try (Connection connection = DBConnection.connect()) {
            if (connection == null) {
                showAlert(Alert.AlertType.ERROR, "Database Error", "Unable to initialize data layer connectivity.");
                return;
            }

            // Lock atomic state transition
            connection.setAutoCommit(false);

            try (CallableStatement masterCall = connection.prepareCall(masterProcedureSQL)) {
                masterCall.setString(1, userId);
                masterCall.setString(2, userName);
                masterCall.setString(3, contact);
                masterCall.setString(4, hashedPassword);
                masterCall.setDate(5, sqlAssignedDate);
                masterCall.setInt(6, courtId); // New mapping allocation
                masterCall.registerOutParameter(7, Types.VARCHAR); // Status out param shift

                masterCall.execute();
                String status = masterCall.getString(7);

                if ("SUCCESS".equals(status)) {

                    // Master rows initialized, now process dynamic array entries
                    try (CallableStatement skillCall = connection.prepareCall(nestedSkillSQL)) {
                        for (String skill : selectedSkills) {
                            skillCall.setString(1, userId);
                            skillCall.setString(2, skill);
                            skillCall.addBatch();
                        }
                        skillCall.executeBatch();
                    }

                    connection.commit();
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Stenographer registered securely inside Court context!");
                    clearFields();

                } else if ("USER_ALREADY_EXISTS".equals(status)) {
                    connection.rollback();
                    showAlert(Alert.AlertType.ERROR, "Identity Conflict", "The User ID '" + userId + "' is already taken.");
                } else {
                    connection.rollback();
                    showAlert(Alert.AlertType.ERROR, "System Failure", "The database failed to parse processing parameters.");
                }

            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Exception", "An internal transaction architecture error occurred.");
            e.printStackTrace();
        }
    }

    private void clearFields() {
        userIdField.clear();
        userNameField.clear();
        contactField.clear();
        passwordField.clear();
        assignedDatePicker.setValue(null);
        courtComboBox.getSelectionModel().clearSelection();
        skillComboBox.getSelectionModel().clearSelection();
        selectedSkills.clear();
    }

    private void showAlert(Alert.AlertType alertType, String title, String message) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}