package com.example.myapp;

import database.DBConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import java.io.*;
import java.nio.file.*;
import java.sql.*;

public class EvidenceFormController {
    @FXML private TextField txtCaseId, txtPartyId, txtEvidenceType;
    @FXML private Label lblFilePath;
    private File selectedFile;

    @FXML
    private void handleFileSelect() {
        FileChooser fc = new FileChooser();
        selectedFile = fc.showOpenDialog(null);
        if (selectedFile != null) lblFilePath.setText(selectedFile.getName());
    }

    @FXML
    public void handleUpload() {
        if (txtCaseId.getText().isEmpty() || selectedFile == null) return;

        try {
            // Save file to project folder
            Path targetDir = Paths.get("evidence_storage");
            Files.createDirectories(targetDir);
            Path targetPath = targetDir.resolve(System.currentTimeMillis() + "_" + selectedFile.getName());
            Files.copy(selectedFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            // Save metadata
            try (Connection conn = DBConnection.connect();
                 CallableStatement stmt = conn.prepareCall("{call add_evidence_record(?, ?, ?, ?, ?)}")) {
                stmt.setInt(1, Integer.parseInt(txtCaseId.getText()));
                stmt.setInt(2, Integer.parseInt(txtPartyId.getText()));
                stmt.setString(3, targetPath.toString());
                stmt.setString(4, txtEvidenceType.getText());
                stmt.registerOutParameter(5, Types.NUMERIC);
                stmt.execute();

                new Alert(Alert.AlertType.INFORMATION, "Evidence ID " + stmt.getLong(5) + " saved.").show();
                clearFields();
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML
    public void clearFields() {
        txtCaseId.clear(); txtPartyId.clear(); txtEvidenceType.clear();
        lblFilePath.setText("No file selected");
        selectedFile = null;
    }
}