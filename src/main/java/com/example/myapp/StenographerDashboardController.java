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
    @FXML private Button btnHireLawyer;
    @FXML private VBox mainContentArea;
    @FXML private Button enterPetitionButton;
    @FXML private Button enterAnswerButton;
    @FXML private Button enterFIRButton;
    @FXML private Button enterRentalButton;
    @FXML private Button createRosterButton;
    @FXML private Button startHearingButton;
    @FXML private Button btnEvidence;

    private Parent defaultHomeView;
    private String loggedInStenoId;

    @FXML
    public void initialize() {
        LocalDate now = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        dateLabel.setText(now.format(formatter));

        logoutButton.setOnAction(event -> handleLogout());
        dashboardButton.setOnAction(event -> handleHomeClick());
        enterPartyButton.setOnAction(this::handleEnterPartyView);
        btnFileCase.setOnAction(this::handleFileCaseNavigation);
        btnHireLawyer.setOnAction(this::handleHireLawyerNavigation);

        enterFIRButton.setOnAction(e -> renderSubFormWorkspace("/com/example/myapp/FIRForm.fxml"));
        enterRentalButton.setOnAction(e -> renderSubFormWorkspace("/com/example/myapp/RentalAgreementForm.fxml"));
        enterPetitionButton.setOnAction(e -> renderSubFormWorkspace("/com/example/myapp/PetitionForm.fxml"));
        enterAnswerButton.setOnAction(e -> renderSubFormWorkspace("/com/example/myapp/AnswerForm.fxml"));
        btnEvidence.setOnAction(e -> renderSubFormWorkspace("/com/example/myapp/EvidenceForm.fxml"));
        createRosterButton.setOnAction(e -> renderSubFormWorkspace("/com/example/myapp/RosterForm.fxml"));

        startHearingButton.setOnAction(e -> handleViewMyHearings());

        javafx.application.Platform.runLater(() -> {
            defaultHomeView = (Parent) mainBorderPane.getCenter();
        });
    }

    public void setStenoData(String name, String id) {
        stenoNameLabel.setText(name.toUpperCase());
        welcomeLabel.setText("Welcome, " + name);
        this.loggedInStenoId = id;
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

    @FXML
    private void handleHireLawyerNavigation(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/HireLawyerForm.fxml"));
            Parent hireLawyerView = loader.load();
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

    @FXML
    private void handleViewMyHearings() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/myapp/StenoRosterView.fxml"));
            Parent root = loader.load();
            StenoRosterController ctrl = loader.getController();
            ctrl.setStenoId(this.loggedInStenoId);
            mainBorderPane.setCenter(root);
        } catch (IOException e) {
            System.err.println("Error loading StenoRosterView: " + e.getMessage());
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setContentText("Unable to open My Hearings panel. Please check application logs.");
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

    private void renderSubFormWorkspace(String resourcePath) {
        try {
            java.net.URL fxmlLocation = getClass().getResource(resourcePath);
            if (fxmlLocation == null) {
                throw new java.io.IOException("Resource file not found at path: " + resourcePath);
            }
            FXMLLoader loader = new FXMLLoader(fxmlLocation);
            Parent viewNode = loader.load();
            mainBorderPane.setCenter(viewNode);
        } catch (IOException ex) {
            System.err.println("FXMLLoader Path Error: " + ex.getMessage());
            Alert popup = new Alert(Alert.AlertType.ERROR);
            popup.setTitle("Interface File Error");
            popup.setHeaderText("View File Missing");
            popup.setContentText("Ensure your FXML files are located exactly under:\n" +
                    "src/main/resources" + resourcePath);
            popup.showAndWait();
        }
    }
}