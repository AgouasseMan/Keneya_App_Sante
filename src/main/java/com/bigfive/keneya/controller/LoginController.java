package com.bigfive.keneya.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

public class LoginController {

    @FXML private Button btnRolePatient;
    @FXML private Button btnRoleMedecin;
    @FXML private Button btnRoleAdmin;

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisibleField;
    @FXML private Button togglePasswordButton;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    private String selectedRole = "PATIENT";
    private boolean motDePasseVisible = false;

    @FXML
    public void initialize() {
        if (passwordVisibleField != null && passwordField != null) {
            passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        }
        handleSelectPatient();
    }

    @FXML
    private void handleTogglePassword() {
        motDePasseVisible = !motDePasseVisible;

        passwordVisibleField.setVisible(motDePasseVisible);
        passwordVisibleField.setManaged(motDePasseVisible);

        passwordField.setVisible(!motDePasseVisible);
        passwordField.setManaged(!motDePasseVisible);

        togglePasswordButton.setText(motDePasseVisible ? "🙈" : "👁");
    }

    private String getMotDePasseSaisi() {
        String valeur = motDePasseVisible ? passwordVisibleField.getText() : passwordField.getText();
        return valeur == null ? "" : valeur;
    }

    @FXML
    private void handleSelectPatient() {
        selectedRole = "PATIENT";
        activerOngletRole(btnRolePatient);
        emailField.setPromptText("jean.kone@keneya.ci");
        masquerErreur();
    }

    @FXML
    private void handleSelectMedecin() {
        selectedRole = "MEDECIN";
        activerOngletRole(btnRoleMedecin);
        emailField.setPromptText("yao.kouassi@keneya.ci");
        masquerErreur();
    }

    @FXML
    private void handleSelectAdmin() {
        selectedRole = "ADMIN";
        activerOngletRole(btnRoleAdmin);
        emailField.setPromptText("admin@keneya.ci");
        masquerErreur();
    }

    private void activerOngletRole(Button actif) {
        for (Button btn : List.of(btnRolePatient, btnRoleMedecin, btnRoleAdmin)) {
            btn.getStyleClass().removeAll("onglet-role", "onglet-role-actif");
            btn.getStyleClass().add(btn == actif ? "onglet-role-actif" : "onglet-role");
        }
    }

    @FXML
    private void handleLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main_layout.fxml"));
            Parent root = loader.load();

            MainLayoutController mainController = loader.getController();
            mainController.setRole(selectedRole);

            Stage stage = (Stage) loginButton.getScene().getWindow();
            boolean wasMaximized = stage.isMaximized();
            boolean wasFullScreen = stage.isFullScreen();

            stage.setScene(new Scene(root, 1280, 680));
            stage.setResizable(true);

            if (wasFullScreen) {
                stage.setFullScreen(true);
            } else if (wasMaximized) {
                stage.setMaximized(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            afficherErreur("Impossible d'ouvrir l'espace " + selectedRole + ".");
        }
    }

    @FXML
    private void handleMotDePasseOublie() {
        ouvrirModaleSimple(
                "Réinitialisation du mot de passe",
                "Saisissez votre adresse e-mail professionnelle ou familiale pour recevoir un lien de réinitialisation sécurisé.",
                "Envoyer le lien"
        );
    }

    @FXML
    private void handleCreerCompte() {
        ouvrirModaleSimple(
                "Créer un compte KENEYA",
                "Renseignez votre adresse e-mail pour créer un espace Famille ou demander une validation Praticien.",
                "Continuer"
        );
    }

    private void ouvrirModaleSimple(String titre, String description, String boutonValiderTexte) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initOwner(loginButton.getScene().getWindow());
        modal.setTitle("KENEYA — " + titre);

        VBox box = new VBox(14.0);
        box.setPrefWidth(400.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label lblTit = new Label(titre);
        lblTit.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label lblDesc = new Label(description);
        lblDesc.setWrapText(true);
        lblDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");

        TextField tfMail = new TextField();
        tfMail.setPromptText("nom@exemple.ci");
        tfMail.setPrefHeight(38.0);
        tfMail.getStyleClass().add("champ-texte");

        Label lblFeedback = new Label();
        lblFeedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button btnAnnuler = new Button("Fermer");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnOk = new Button(boutonValiderTexte);
        btnOk.getStyleClass().add("bouton-primaire");
        btnOk.setOnAction(e -> lblFeedback.setText("✓ Demande enregistrée pour " +
                (tfMail.getText().trim().isEmpty() ? "votre adresse" : tfMail.getText().trim())));

        actions.getChildren().addAll(btnAnnuler, btnOk);
        box.getChildren().addAll(lblTit, lblDesc, tfMail, lblFeedback, actions);

        Scene scene = new Scene(box);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    private void afficherErreur(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void masquerErreur() {
        if (errorLabel != null) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }
    }
}