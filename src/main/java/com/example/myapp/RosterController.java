package com.example.myapp;

import database.DBConnection;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class RosterController {
    @FXML private TableView<ObservableList<String>> tableAssignments, tablePublished;
    @FXML private TextField txtCaseId, txtJudgeId, txtCourtId, txtTimeSlot;
    @FXML private DatePicker datePicker;

    @FXML
    public void initialize() {
        // Setup columns for the tables
        setupTable(tableAssignments, "Case ID", "Judge ID");
        setupTable(tablePublished, "Date", "Time", "Case ID");

        // Listener to populate fields when a row is selected
        tableAssignments.getSelectionModel().selectedItemProperty().addListener((o, old, n) -> {
            if (n != null) {
                txtCaseId.setText(n.get(0));
                txtJudgeId.setText(n.get(1));
            }
        });

        loadAssignments();
        loadPublishedRoster();
    }

    private void setupTable(TableView<ObservableList<String>> table, String... headers) {
        table.getColumns().clear(); // Prevent duplicate columns on re-initialization
        for (int i = 0; i < headers.length; i++) {
            final int index = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(headers[i]);
            col.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(index)));
            table.getColumns().add(col);
        }
    }

    private void loadAssignments() {
        // FILTER: Only show cases that are NOT decided AND only the currently ACTIVE judge
        String sql = "SELECT CJ.Case_ID, CJ.Judge_ID FROM CASE_JUDGE CJ " +
                "JOIN \"CASE\" C ON CJ.CASE_ID = C.CASE_ID " +
                "WHERE C.STATUS != 'Decided' AND CJ.STATUS = 'ACTIVE'";
        fillTable(tableAssignments, sql, 2);
    }

    private void loadPublishedRoster() {
        // FILTER: Only show published slots for cases that are NOT decided
        String sql = "SELECT TO_CHAR(R.RosterDate, 'YYYY-MM-DD'), RT.TimeSlot, RT.Case_ID " +
                "FROM ROSTER R JOIN ROSTER_TIME RT ON R.Roster_ID = RT.Roster_ID " +
                "JOIN \"CASE\" C ON RT.Case_ID = C.CASE_ID " +
                "WHERE C.STATUS != 'Decided' " +
                "ORDER BY R.RosterDate DESC";
        fillTable(tablePublished, sql, 3);
    }

    private void fillTable(TableView<ObservableList<String>> table, String sql, int colCount) {
        try (Connection conn = DBConnection.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (int i = 1; i <= colCount; i++) row.add(rs.getString(i));
                data.add(row);
            }
            table.setItems(data);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handlePublish() {
        if (datePicker.getValue() == null || txtCaseId.getText().isEmpty() || txtJudgeId.getText().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please select a Case and Judge, and set a date.").show();
            return;
        }

        try (Connection conn = DBConnection.connect();
             CallableStatement stmt = conn.prepareCall("{call publish_full_roster(?, ?, ?, ?, ?)}")) {
            stmt.setInt(1, Integer.parseInt(txtCaseId.getText()));
            stmt.setInt(2, Integer.parseInt(txtCourtId.getText()));
            stmt.setString(3, txtJudgeId.getText());
            stmt.setDate(4, Date.valueOf(datePicker.getValue()));
            stmt.setString(5, txtTimeSlot.getText());
            stmt.execute();

            new Alert(Alert.AlertType.INFORMATION, "Roster Published!").show();
            loadPublishedRoster();
            txtCaseId.clear();
            txtJudgeId.clear();
            txtTimeSlot.clear();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Error: " + e.getMessage()).show();
        }
    }
}