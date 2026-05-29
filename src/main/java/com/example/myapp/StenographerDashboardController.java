package com.example.myapp;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class StenographerDashboardController {

    @FXML private Label dateLabel;
    @FXML private Label stenoNameLabel;
    @FXML private Label welcomeLabel;
    @FXML private BorderPane mainBorderPane;
    @FXML private Button logoutButton;
    @FXML private Button dashboardButton;

    @FXML private Button enterPartyButton;
    @FXML private Button btnFileCase;

    // 🌟 New structural button component linked from FXML layout
    @FXML private Button btnHireLawyer;

    @FXML private VBox mainContentArea;
    @FXML private Button enterPetitionButton;
    @FXML private Button enterAnswerButton;
    @FXML private Button enterFIRButton;
    @FXML private Button enterRentalButton;
    @FXML private Button createRosterButton;
    @FXML private Button startHearingButton;

    private Parent defaultHomeView;

    @FXML
    public void initialize() {
        LocalDate now = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        dateLabel.setText(now.format(formatter));

        logoutButton.setOnAction(event -> handleLogout());
        dashboardButton.setOnAction(event -> handleHomeClick());
        enterPartyButton.setOnAction(this::handleEnterPartyView);
        btnFileCase.setOnAction(this::handleFileCaseNavigation);

        // 🌟 Binding action listener initialization for Hire Lawyer view navigation
        btnHireLawyer.setOnAction(this::handleHireLawyerNavigation);

        javafx.application.Platform.runLater(() -> {
            defaultHomeView = (Parent) mainBorderPane.getCenter();
        });
    }

    public void setStenoData(String name) {
        stenoNameLabel.setText(name.toUpperCase());
        welcomeLabel.setText("Welcome, " + name);
    }

    @FXML
    private void handleHomeClick() {
        if (defaultHomeView != null) {
            mainBorderPane.setCenter(defaultHomeView);
        }
    }

    @FXML
    private void handleEnterPartyView(ActionEvent event) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/com/example/myapp/EnterPartyForm.fxml"));
            Parent root = fxmlLoader.load();
            mainBorderPane.setCenter(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleFileCaseNavigation(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/FileCaseForm.fxml"));
            Parent fileCaseView = loader.load();
            mainBorderPane.setCenter(fileCaseView);
        } catch (IOException e) {
            System.err.println("Error swapping content views to FileCaseForm: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 🌟 New controller navigation method for core content swapping routine
    @FXML
    private void handleHireLawyerNavigation(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/HireLawyerForm.fxml"));
            Parent hireLawyerView = loader.load();

            // Set layout cleanly into the center container node
            mainBorderPane.setCenter(hireLawyerView);

        } catch (IOException e) {
            System.err.println("Error swapping content views to HireLawyerForm: " + e.getMessage());
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText(null);
            alert.setContentText("Unable to open the Lawyer Hiring panel. Please check application logs.");
            alert.showAndWait();
        }
    }

    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/LoginPage.fxml"));
            Parent loginRoot = loader.load();
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(loginRoot));
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}