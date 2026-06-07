package com.example.myapp;

import database.DBConnection;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import java.io.IOException;
import java.sql.*;
import java.util.*;

public class JudgeRosterViewController {
    @FXML private TableView<Map<String, Object>> rosterTable;
    @FXML private TableColumn<Map<String, Object>, String> colDate, colTime, colCase;
    @FXML private TableColumn<Map<String, Object>, Void> colAction;

    private String judgeId;

    public void setJudgeId(String judgeId) {
        this.judgeId = judgeId;
        Platform.runLater(this::loadData);
    }

    @FXML
    public void initialize() {
        colDate.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("ROSTERDATE", ""))));
        colTime.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("TIMESLOT", ""))));
        colCase.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("CASE_ID", ""))));

        colAction.setCellFactory(param -> new TableCell<>() {
            private final Button btn = new Button("Open Hearing");
            {
                btn.setStyle("-fx-background-color: #2E7D32; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 20; -fx-padding: 5 15; -fx-cursor: hand;");
                btn.setOnAction(e -> handleHearingAccess(getTableView().getItems().get(getIndex())));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void loadData() {
        if (judgeId == null || rosterTable == null) return;
        String sql = "SELECT * FROM VIEW_JUDGE_ROSTER WHERE JUDGE_ID = ? ORDER BY RosterDate ASC, TimeSlot ASC";
        try (Connection conn = DBConnection.connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, this.judgeId);
            ResultSet rs = pstmt.executeQuery();
            ObservableList<Map<String, Object>> data = FXCollections.observableArrayList();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("ROSTERDATE", rs.getString("ROSTERDATE"));
                row.put("TIMESLOT", rs.getString("TIMESLOT"));
                row.put("CASE_ID", rs.getString("CASE_ID"));
                row.put("CASETITLE", rs.getString("CASETITLE"));
                data.add(row);
            }
            rosterTable.setItems(data);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void handleHearingAccess(Map<String, Object> caseData) {
        String caseId = caseData.get("CASE_ID").toString();
        int existingId = getExistingHearingId(caseId);
        if (existingId > 0) loadJudgeHearingWorkspace(existingId, Integer.parseInt(caseId));
        else promptForStenoAndStart(caseData);
    }

    private int getExistingHearingId(String caseId) {
        // Match PENDING (steno not yet submitted) OR COMPLETED (steno submitted, judge's turn)
        // Do NOT match ADJOURNED — that needs a fresh hearing
        String sql = "SELECT HEARING_ID FROM HEARING WHERE CASE_ID = ? " +
                "AND STATUS IN ('PENDING', 'COMPLETED') " +
                "ORDER BY HEARING_ID DESC FETCH FIRST 1 ROW ONLY";
        try (Connection conn = DBConnection.connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, caseId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("HEARING_ID");
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    private void promptForStenoAndStart(Map<String, Object> caseData) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Assign Stenographer");
        dialog.setHeaderText("New hearing. Enter Stenographer ID:");
        dialog.showAndWait().ifPresent(stenoId -> callStartHearingProc(caseData, stenoId));
    }

    private void callStartHearingProc(Map<String, Object> caseData, String stenoId) {
        String sql = "{CALL sp_start_hearing(?, ?, ?, ?)}";
        try (Connection conn = DBConnection.connect(); CallableStatement cstmt = conn.prepareCall(sql)) {
            cstmt.setInt(1, Integer.parseInt(caseData.get("CASE_ID").toString()));
            cstmt.setString(2, this.judgeId);
            cstmt.setString(3, stenoId);
            cstmt.registerOutParameter(4, Types.INTEGER);
            cstmt.execute();
            loadJudgeHearingWorkspace(cstmt.getInt(4), Integer.parseInt(caseData.get("CASE_ID").toString()));
        } catch (SQLException e) { new Alert(Alert.AlertType.ERROR, e.getMessage()).show(); }
    }

    private void loadJudgeHearingWorkspace(int hId, int cId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/JudgeHearing.fxml"));
            Parent root = loader.load();
            JudgeHearingController ctrl = loader.getController();
            // PASS THE ACTUAL JUDGE ID HERE
            ctrl.initData(hId, cId, this.judgeId);
            BorderPane mainLayout = (BorderPane) rosterTable.getScene().getRoot();
            mainLayout.setCenter(root);
        } catch (IOException e) { e.printStackTrace(); }
    }
}