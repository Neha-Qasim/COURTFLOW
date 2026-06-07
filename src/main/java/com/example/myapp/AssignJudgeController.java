package com.example.myapp;

import database.DBConnection;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class AssignJudgeController {
    @FXML private TableView<ObservableList<String>> tableCases, tableJudges;
    @FXML private TableColumn<ObservableList<String>, String> colCaseId, colCaseTitle, colCaseStatus;
    @FXML private TableColumn<ObservableList<String>, String> colJudgeId, colJudgeSpec;
    @FXML private TextField txtCaseId, txtJudgeId;

    private int courtId;

    public void setCourtId(int courtId) {
        this.courtId = courtId;
        loadData();
    }

    @FXML
    public void initialize() {
        colCaseId.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(0)));
        colCaseTitle.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(1)));
        colCaseStatus.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(2)));

        colJudgeId.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(0)));
        colJudgeSpec.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(1)));

        // ROW FACTORY: Keep rows selectable even if already assigned
        tableCases.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(ObservableList<String> item, boolean empty) {
                super.updateItem(item, empty);
                if (!empty && item != null && "Assigned".equalsIgnoreCase(item.get(2))) {
                    setStyle("-fx-background-color: #d3d3d3;"); // Visual hint that it's active
                } else { setStyle(""); }
            }
        });

        // SELECTION: Allow selection of any row for reassignment
        tableCases.getSelectionModel().selectedItemProperty().addListener((o, old, n) -> {
            if (n != null) txtCaseId.setText(n.get(0));
        });
        tableJudges.getSelectionModel().selectedItemProperty().addListener((o, old, n) -> {
            if (n != null) txtJudgeId.setText(n.get(0));
        });
    }

    private void loadData() {
        if (courtId == 0) return;

        // Load cases (exclude decided ones)
        String caseSql = "SELECT CASE_ID, CASETITLE, STATUS FROM \"CASE\" WHERE COURTID = ? AND STATUS NOT IN ('Decided')";

        String judgeSql = "SELECT J.JUDGE_ID, J.SPECIALIZATION FROM JUDGE J " +
                "JOIN COURT_USER U ON J.JUDGE_ID = U.USER_ID WHERE U.COURTID = ?";

        loadTable(tableCases, caseSql, 3);
        loadTable(tableJudges, judgeSql, 2);
    }

    private void loadTable(TableView<ObservableList<String>> table, String sql, int colCount) {
        try (Connection conn = DBConnection.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, this.courtId);
            ResultSet rs = pstmt.executeQuery();
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (int i = 1; i <= colCount; i++) row.add(rs.getString(i));
                data.add(row);
            }
            table.setItems(data);
        } catch (SQLException e) {
            showError("Data Load Error", e.getMessage());
        }
    }

    @FXML
    public void handleAssign() {
        if (txtCaseId.getText().isEmpty() || txtJudgeId.getText().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Input Required", "Please select a Case and a Judge.");
            return;
        }

        // Add Confirmation for reassignment
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Confirm assignment/reassignment?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.connect();
                 CallableStatement stmt = conn.prepareCall("{call assign_judge_to_case(?, ?)}")) {
                stmt.setInt(1, Integer.parseInt(txtCaseId.getText()));
                stmt.setString(2, txtJudgeId.getText());
                stmt.execute();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Judge assigned successfully.");
                handleReset();
                loadData();
            } catch (SQLException e) {
                showError("Assignment Failed", e.getMessage());
            }
        }
    }

    @FXML private void handleReset() {
        txtCaseId.clear(); txtJudgeId.clear();
        tableCases.getSelectionModel().clearSelection();
        tableJudges.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type); alert.setTitle(title); alert.setHeaderText(null);
        alert.setContentText(content); alert.showAndWait();
    }
    private void showError(String title, String content) { showAlert(Alert.AlertType.ERROR, title, content); }
}