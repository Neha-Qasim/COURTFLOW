package com.example.myapp;

import database.DBConnection;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class HomeController {
    @FXML private Label lblNewCases, lblActiveCases, lblDecidedCases, lblScheduledCases;
    @FXML private TableView<ObservableList<String>> tableJudgeWorkload;
    @FXML private TableColumn<ObservableList<String>, String> colJudgeId, colCaseCount;

    private int courtId;

    public void setCourtId(int courtId) {
        this.courtId = courtId;
        refreshData();
    }

    @FXML
    public void initialize() {
        colJudgeId.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(0)));
        colCaseCount.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().get(1)));
    }

    public void refreshData() {
        String statSql = "SELECT * FROM VIEW_ADMIN_STATS WHERE COURTID = ?";
        String workloadSql = "SELECT * FROM VIEW_JUDGE_WORKLOAD WHERE COURTID = ?";

        try (Connection conn = DBConnection.connect();
             PreparedStatement ps1 = conn.prepareStatement(statSql);
             PreparedStatement ps2 = conn.prepareStatement(workloadSql)) {

            ps1.setInt(1, this.courtId);
            try (ResultSet rs = ps1.executeQuery()) {
                if (rs.next()) {
                    lblNewCases.setText(rs.getString("NEW_CASES"));
                    lblActiveCases.setText(rs.getString("ACTIVE_CASES"));
                    lblDecidedCases.setText(rs.getString("DECIDED_CASES"));
                    lblScheduledCases.setText(rs.getString("SCHEDULED_CASES"));
                } else {
                    lblNewCases.setText("0");
                    lblActiveCases.setText("0");
                    lblDecidedCases.setText("0");
                    lblScheduledCases.setText("0");
                }
            }

            ps2.setInt(1, this.courtId);
            try (ResultSet rs2 = ps2.executeQuery()) {
                ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
                while (rs2.next()) {
                    ObservableList<String> row = FXCollections.observableArrayList();
                    row.add(rs2.getString("JUDGE_ID"));
                    row.add(rs2.getString("ASSIGNED_CASES"));
                    data.add(row);
                }
                tableJudgeWorkload.setItems(data);
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }
}