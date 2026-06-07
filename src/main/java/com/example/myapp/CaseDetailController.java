package com.example.myapp;

import database.DBConnection;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import javafx.geometry.Insets;
import java.sql.*;
import java.util.*;

public class CaseDetailController {
    @FXML private Label lblTitle, lblDesc;
    @FXML private StackPane detailWorkspace;
    @FXML private ComboBox<String> docSelector;

    // These MUST match the fx:id in ALL sub-FXML files
    @FXML private Label docTitle;
    @FXML private Label lblRef;
    @FXML private Label lblDetails;

    private int currentCaseId;
    private String lastSelectedDoc = "";

    @FXML
    public void initialize() {
        if (docSelector != null) {
            docSelector.getItems().setAll("FIR", "PETITION", "RENTAL", "ANSWER");
        }
    }

    public void setCaseData(Map<String, Object> data) {
        lblTitle.setText(data.getOrDefault("CASETITLE", "Unknown Case").toString());
        lblDesc.setText(data.getOrDefault("DESCRIPTION", "").toString());
        this.currentCaseId = Integer.parseInt(data.get("CASE_ID").toString());
    }

    @FXML
    public void handleDocumentSelection() {
        String selected = docSelector.getValue();
        if (selected == null || selected.equals(lastSelectedDoc)) return;

        lastSelectedDoc = selected;
        detailWorkspace.getChildren().clear();
        try {
            String fxmlFile = "/com/example/myapp/judge" + selected.toLowerCase() + "view.fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
            loader.setController(this);

            Parent view = loader.load();
            populateJudicialData(selected);
            detailWorkspace.getChildren().add(view);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void populateJudicialData(String type) {
        // Now selecting * so we can access all columns found in your updated Views
        String sql = "SELECT * FROM VIEW_" + type.toUpperCase() + "_DETAILS WHERE CASE_ID = ?";
        try (Connection conn = DBConnection.connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, currentCaseId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                docTitle.setText("Judicial View: " + type);
                lblRef.setText("Ref: " + (rs.getString("REF_VAL") != null ? rs.getString("REF_VAL") : "N/A"));

                // Dynamically build the detail text from all available columns
                StringBuilder details = new StringBuilder();
                ResultSetMetaData meta = rs.getMetaData();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    String colName = meta.getColumnName(i);
                    // Skip technical IDs we already displayed
                    if (colName.equalsIgnoreCase("CASE_ID") || colName.equalsIgnoreCase("REF_VAL")) continue;

                    details.append(colName.replace("_", " ")).append(": ")
                            .append(rs.getString(i)).append("\n");
                }
                lblDetails.setText(details.toString());
            } else {
                lblDetails.setText("No data found for this case.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            lblDetails.setText("Error loading judicial data.");
        }
    }

    @FXML
    public void viewPartyDetails() {
        lastSelectedDoc = "";
        detailWorkspace.getChildren().clear();
        TableView<Map<String, Object>> partyTable = new TableView<>();
        partyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Map<String, Object>, String> colName = new TableColumn<>("Party Name");
        colName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("PARTYNAME", "N/A"))));

        TableColumn<Map<String, Object>, String> colRole = new TableColumn<>("Role");
        colRole.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("ROLE", "N/A"))));

        TableColumn<Map<String, Object>, String> colLawyer = new TableColumn<>("Lawyer");
        colLawyer.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("LAWYERNAME", "Not Assigned"))));

        partyTable.getColumns().addAll(colName, colRole, colLawyer);
        loadPartyData(partyTable);
        detailWorkspace.getChildren().add(partyTable);
    }

    private void loadPartyData(TableView<Map<String, Object>> table) {
        String sql = "{call GET_PARTY_DETAILS(?, ?)}";
        try (Connection conn = DBConnection.connect(); CallableStatement stmt = conn.prepareCall(sql)) {
            stmt.setInt(1, currentCaseId);
            stmt.registerOutParameter(2, java.sql.Types.REF_CURSOR);
            stmt.execute();
            ResultSet rs = (ResultSet) stmt.getObject(2);
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("PARTYNAME", rs.getString("PARTYNAME"));
                row.put("ROLE", rs.getString("ROLE"));
                row.put("LAWYERNAME", rs.getString("LAWYERNAME"));
                table.getItems().add(row);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML
    private void viewFullHearingHistory() {
        detailWorkspace.getChildren().clear();

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        VBox historyContainer = new VBox(15);
        historyContainer.setPadding(new Insets(20));

        // Simple SELECT from the View
        String sql = "SELECT * FROM VIEW_CASE_HEARING_HISTORY WHERE CASE_ID = ?";

        try (Connection conn = DBConnection.connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, currentCaseId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("HearingCard.fxml"));
                Parent card = loader.load();
                HearingCardController controller = loader.getController();

                // Still using the same controller logic
                controller.setHearingData(rs);
                historyContainer.getChildren().add(card);
            }

            scrollPane.setContent(historyContainer);
            detailWorkspace.getChildren().add(scrollPane);

        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Error loading history.").show();
        }
    }
}