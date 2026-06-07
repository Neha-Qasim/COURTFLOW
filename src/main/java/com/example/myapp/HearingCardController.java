package com.example.myapp;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import java.sql.ResultSet;
import java.sql.SQLException;

public class HearingCardController {
    @FXML private Label dateLabel, statusLabel, adjLabel;
    @FXML private TextArea notesArea, witnessArea, plaintiffArea, defendantArea;

    /**
     * Populates the card UI with hearing data.
     * Uses null-checking to ensure a clean UI display.
     */
    public void setHearingData(ResultSet rs) throws SQLException {
        // Set basic fields
        dateLabel.setText("Date: " + (rs.getDate("HEARING_DATE") != null ? rs.getDate("HEARING_DATE").toString() : "N/A"));
        statusLabel.setText("Status: " + (rs.getString("STATUS") != null ? rs.getString("STATUS") : "Unknown"));

        // Use a helper to set TextArea content safely
        notesArea.setText(formatAreaContent("Notes", rs.getString("HEARING_NOTES")));
        witnessArea.setText(formatAreaContent("Witness Statements", rs.getString("WITNESS_STATEMENTS")));
        plaintiffArea.setText(formatAreaContent("Plaintiff Statements", rs.getString("PLAINTIFF_STATEMENTS")));
        defendantArea.setText(formatAreaContent("Defendant Statements", rs.getString("DEFENDANT_STATEMENTS")));

        // Handle Adjournment conditionally
        String adjReason = rs.getString("ADJOURNMENT_REASON");
        if (adjReason != null && !adjReason.isEmpty()) {
            String adjDate = (rs.getDate("ADJOURNMENT_DATE") != null) ? rs.getDate("ADJOURNMENT_DATE").toString() : "Unknown Date";
            adjLabel.setText("ADJOURNED (" + adjDate + "): " + adjReason);
            adjLabel.setVisible(true);
        } else {
            adjLabel.setVisible(false); // Hide the label entirely if no adjournment
        }
    }

    /**
     * Formats the content for TextAreas to avoid 'null' strings.
     */
    private String formatAreaContent(String label, String content) {
        return label + ":\n" + (content != null && !content.isEmpty() ? content : "No records available.");
    }
}