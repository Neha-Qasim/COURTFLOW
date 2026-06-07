package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import java.sql.*;

public class JudgeHearingController {
    @FXML private TextArea judgeNotesArea;
    @FXML private Button btnDecide, btnAdjourn;

    private int hearingId, caseId;
    private String judgeId;

    public void initData(int hId, int cId, String jId) {
        this.hearingId = hId;
        this.caseId = cId;
        this.judgeId = jId;

        btnDecide.setDisable(true);
        btnAdjourn.setDisable(true);

        checkStatus();
        loadExistingNotes(); // ADDED
    }

    // ADDED: load previously saved notes when judge reopens workspace
    private void loadExistingNotes() {
        String sql = "SELECT HEARING_NOTES FROM HEARING WHERE HEARING_ID = ?";
        try (Connection conn = DBConnection.connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hearingId);
            ResultSet rs = ps.executeQuery();
            if (rs.next() && rs.getString("HEARING_NOTES") != null) {
                judgeNotesArea.setText(rs.getString("HEARING_NOTES"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // ADDED: saves notes + time to HEARING table always
    private void saveNotesAndTime() {
        String sql = "UPDATE HEARING SET HEARING_NOTES = ?, HEARING_TIME = TO_CHAR(SYSDATE, 'HH:MI AM') " +
                "WHERE HEARING_ID = ?";
        try (Connection conn = DBConnection.connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, judgeNotesArea.getText().trim());
            ps.setInt(2, hearingId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void checkStatus() {
        String sql = "SELECT STATUS FROM HEARING WHERE HEARING_ID = ?";
        try (Connection conn = DBConnection.connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hearingId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String status = rs.getString("STATUS");
                boolean canAct = "COMPLETED".equalsIgnoreCase(status);
                boolean alreadyDone = "ADJOURNED".equalsIgnoreCase(status);
                btnDecide.setDisable(!canAct || alreadyDone);
                btnAdjourn.setDisable(!canAct || alreadyDone);
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleDecide() {
        if (judgeNotesArea.getText() == null || judgeNotesArea.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Judgment description cannot be empty.").show();
            return;
        }

        saveNotesAndTime(); // ADDED: save to HEARING table first

        String sql = "{CALL sp_decide_case(?, ?, ?, ?)}";
        try (Connection conn = DBConnection.connect();
             CallableStatement cs = conn.prepareCall(sql)) {

            cs.setInt(1, hearingId);
            cs.setInt(2, caseId);
            cs.setString(3, judgeId);
            cs.setString(4, judgeNotesArea.getText().trim());
            cs.execute();

            new Alert(Alert.AlertType.INFORMATION, "Judgment recorded successfully.").show();
            btnDecide.setDisable(true);
            btnAdjourn.setDisable(true);

        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, "Database Error: " + e.getMessage()).show();
        }
    }

    @FXML
    private void handleAdjourn() {
        if (judgeNotesArea.getText() == null || judgeNotesArea.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please enter hearing notes before adjourning.").show();
            return;
        }

        saveNotesAndTime(); // ADDED: save to HEARING table before adjourning

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/AdjournForm.fxml"));
            Parent root = loader.load();

            AdjournController ctrl = loader.getController();
            ctrl.setData(hearingId, caseId);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Adjourn Hearing");
            stage.setScene(new Scene(root));
            stage.showAndWait();

            checkStatus();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not open adjournment form.").show();
            e.printStackTrace();
        }
    }
}