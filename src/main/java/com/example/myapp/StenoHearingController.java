package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;

import java.io.IOException;
import java.sql.*;

public class StenoHearingController {
    @FXML private TextArea witnessArea, plaintiffArea, defendantArea;
    @FXML private Button btnSubmit;

    private int hearingId;
    private String stenoId; // ADDED

    // UPDATED: replaces setHearingId
    public void setData(int hId, String sId) {
        this.hearingId = hId;
        this.stenoId = sId;
    }

    @FXML
    private void handleStenoSubmit() {
        if (witnessArea.getText().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Statements cannot be empty.").show();
            return;
        }

        String sql = "UPDATE HEARING SET WITNESS_STATEMENTS = ?, PLAINTIFF_STATEMENTS = ?, " +
                "DEFENDANT_STATEMENTS = ?, STATUS = 'COMPLETED' WHERE HEARING_ID = ?";

        try (Connection conn = DBConnection.connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, witnessArea.getText());
            ps.setString(2, plaintiffArea.getText());
            ps.setString(3, defendantArea.getText());
            ps.setInt(4, hearingId);
            ps.executeUpdate();

            new Alert(Alert.AlertType.INFORMATION, "Statements finalized. The hearing status is now set to COMPLETED.").show();

            // UPDATED: navigate back to steno roster instead of locking UI
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/StenoRosterView.fxml"));
            BorderPane mainPane = (BorderPane) btnSubmit.getScene().getRoot();
            mainPane.setCenter(loader.load());

            // Re-pass stenoId so roster reloads correctly
            StenoRosterController ctrl = loader.getController();
            ctrl.setStenoId(stenoId);

        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage()).show();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}