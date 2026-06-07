package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.sql.*;

public class AdjournController {
    @FXML private DatePicker adjDatePicker;
    @FXML private TextArea adjReasonArea;
    @FXML private TextField newTimeslotField; // Add this to your AdjournForm.fxml too

    private int hearingId;
    private int caseId;

    public void setData(int hId, int cId) {
        this.hearingId = hId;
        this.caseId = cId;
    }

    @FXML
    private void handleConfirm() {
        if (adjDatePicker.getValue() == null
                || adjReasonArea.getText().trim().isEmpty()
                || newTimeslotField.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please fill all fields including the new time slot.").show();
            return;
        }

        String sql = "{CALL sp_adjourn_hearing(?, ?, ?, ?, ?)}";

        try (Connection conn = DBConnection.connect();
             CallableStatement cs = conn.prepareCall(sql)) {

            cs.setInt(1, hearingId);
            cs.setInt(2, caseId);
            cs.setDate(3, java.sql.Date.valueOf(adjDatePicker.getValue()));
            cs.setString(4, newTimeslotField.getText().trim());
            cs.setString(5, adjReasonArea.getText().trim());
            cs.execute();

            new Alert(Alert.AlertType.INFORMATION, "Hearing adjourned successfully.").show();

            Stage stage = (Stage) adjDatePicker.getScene().getWindow();
            stage.close();

        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage()).show();
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) adjDatePicker.getScene().getWindow();
        stage.close();
    }
}