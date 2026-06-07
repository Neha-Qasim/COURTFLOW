package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import java.sql.*;

public class JudgeProfileController {
    @FXML private Label lblName, lblEmail, lblCourt, lblPhone, lblSpecialization,
            lblQualification, lblExperience, lblRole;

    private String judgeId;

    // This method is called by the DashboardController
    public void setJudgeId(String id) {
        this.judgeId = id;
        // Since we are setting the ID after the controller is already loaded
        // by the FXMLLoader, we call load here.
        loadProfileData();
    }

    private void loadProfileData() {
        if (judgeId == null || lblName == null) return;

        String sql = "SELECT U.USER_NAME, U.CONTACT, C.COURTNAME, J.SPECIALIZATION, " +
                "J.QUALIFICATION, J.EXPERIENCEYEARS, U.ROLE " +
                "FROM JUDGE J " +
                "JOIN COURT_USER U ON J.JUDGE_ID = U.USER_ID " +
                "JOIN COURT C ON U.COURTID = C.COURTID " +
                "WHERE J.JUDGE_ID = ?";

        try (Connection conn = DBConnection.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, judgeId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                lblName.setText(rs.getString("USER_NAME").toUpperCase());
                lblPhone.setText(rs.getString("CONTACT"));
                lblCourt.setText(rs.getString("COURTNAME"));
                lblSpecialization.setText(rs.getString("SPECIALIZATION"));
                lblQualification.setText(rs.getString("QUALIFICATION"));
                lblExperience.setText(rs.getString("EXPERIENCEYEARS") + " years");
                lblRole.setText(rs.getString("ROLE"));
                lblEmail.setText("N/A");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}