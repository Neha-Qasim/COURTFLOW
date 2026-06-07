package com.example.myapp;

import database.DBConnection;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class StenoRosterController {
    @FXML private TableView<Map<String, Object>> stenoRosterTable;
    @FXML private TableColumn<Map<String, Object>, String> colDate, colCase, colTitle;
    @FXML private TableColumn<Map<String, Object>, Void> colAction;

    private String stenoId;

    public void setStenoId(String id) {
        this.stenoId = id;
        loadData();
    }

    public void initialize() {
        colDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("HEARING_DATE").toString()));
        colCase.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("CASE_ID").toString()));
        colTitle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("CASETITLE").toString()));

        colAction.setCellFactory(param -> new TableCell<>() {
            private final Button btn = new Button("Start Entry");
            {
                btn.setOnAction(e -> openEntryForm(getTableView().getItems().get(getIndex())));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void loadData() {
        // UPDATED: only show PENDING hearings, exclude Decided cases
        String sql = "SELECT H.HEARING_ID, H.HEARING_DATE, H.CASE_ID, C.CASETITLE " +
                "FROM HEARING H JOIN \"CASE\" C ON H.CASE_ID = C.CASE_ID " +
                "WHERE H.STENOGRAPHER_ID = ? " +
                "AND H.STATUS = 'PENDING' " +
                "AND C.STATUS != 'Decided'";
        try (Connection conn = DBConnection.connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, stenoId);
            ResultSet rs = ps.executeQuery();
            ObservableList<Map<String, Object>> data = FXCollections.observableArrayList();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("HEARING_ID", rs.getInt("HEARING_ID"));
                row.put("HEARING_DATE", rs.getDate("HEARING_DATE"));
                row.put("CASE_ID", rs.getInt("CASE_ID"));
                row.put("CASETITLE", rs.getString("CASETITLE"));
                data.add(row);
            }
            stenoRosterTable.setItems(data);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void openEntryForm(Map<String, Object> data) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/StenoHearing.fxml"));
            BorderPane mainPane = (BorderPane) stenoRosterTable.getScene().getRoot();
            mainPane.setCenter(loader.load());

            StenoHearingController ctrl = loader.getController();
            // UPDATED: pass both hearingId and stenoId
            ctrl.setData((int) data.get("HEARING_ID"), stenoId);
        } catch (Exception e) { e.printStackTrace(); }
    }
}