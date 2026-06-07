package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import java.sql.*;
import java.util.*;

public class JudgeCasesController {
    @FXML private FlowPane cardContainer;

    public void setJudgeId(String judgeId) {
        loadCases(judgeId);
    }

    private void loadCases(String judgeId) {
        String sql = "{call GET_JUDGE_CASES(?, ?)}";
        try (Connection conn = DBConnection.connect(); CallableStatement stmt = conn.prepareCall(sql)) {
            stmt.setString(1, judgeId);
            stmt.registerOutParameter(2, java.sql.Types.REF_CURSOR);
            stmt.execute();

            ResultSet rs = (ResultSet) stmt.getObject(2);
            boolean hasCases = false;

            while (rs.next()) {
                hasCases = true;
                Map<String, Object> data = new HashMap<>();
                data.put("CASE_ID", rs.getInt("CASE_ID"));
                data.put("CASETITLE", rs.getString("CASETITLE"));
                data.put("DESCRIPTION", rs.getString("DESCRIPTION"));
                cardContainer.getChildren().add(createCaseCard(data));
            }

            if (!hasCases) {
                showEmptyState();
            }
        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, "Failed to load cases").show();
        }
    }

    private void showEmptyState() {
        Label emptyLabel = new Label("No cases currently assigned to you.");
        emptyLabel.setStyle("-fx-text-fill: #2E7D32; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 20;");
        cardContainer.getChildren().add(emptyLabel);
    }

    private VBox createCaseCard(Map<String, Object> data) {
        // ... (existing code remains the same)
        VBox card = new VBox(8);
        card.setPrefSize(220, 120);
        card.setStyle("-fx-background-color: #E8F5E9; -fx-padding: 15; -fx-background-radius: 12; " +
                "-fx-border-color: #C8E6C9; -fx-border-width: 2; -fx-border-radius: 12; -fx-cursor: hand;");

        Label title = new Label(data.get("CASETITLE").toString());
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: #2E7D32; -fx-font-size: 14px;");

        Label desc = new Label(data.get("DESCRIPTION").toString());
        desc.setWrapText(true);
        desc.setStyle("-fx-text-fill: #666;");

        card.getChildren().addAll(title, desc);
        card.setOnMouseClicked(e -> openDetailView(data));
        return card;
    }

    private void openDetailView(Map<String, Object> data) {
        String fxmlPath = "/com/example/myapp/CaseDetailForm.fxml";
        try {
            java.net.URL fxmlUrl = getClass().getResource(fxmlPath);
            if (fxmlUrl == null) {
                throw new IllegalStateException("FXML file not found: " + fxmlPath);
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();
            CaseDetailController ctrl = loader.getController();
            ctrl.setCaseData(data);

            // Navigate to the central area of the application
            ((BorderPane) cardContainer.getScene().getRoot()).setCenter(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}