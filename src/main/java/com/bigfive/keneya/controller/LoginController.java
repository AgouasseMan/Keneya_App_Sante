package com.bigfive.keneya.controller;

import com.bigfive.keneya.config.DatabaseConnection;
import com.bigfive.keneya.dao.AuthDAO;
import com.bigfive.keneya.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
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

    private final AuthDAO authDAO = new AuthDAO();
    private String selectedRole = "PATIENT";
    private boolean motDePasseVisible = false;

    @FXML
    public void initialize() {
        if (passwordVisibleField != null && passwordField != null) {
            passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        }
        handleSelectPatient();
        String erreurBd = DatabaseConnection.testerConnexionDetail();
        if (erreurBd != null) {
            afficherErreur(erreurBd + "\nRenseignez vos identifiants dans src/main/resources/db.properties.");
        }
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
        emailField.setPromptText("patient@exemple.ci");
        masquerErreur();
    }

    @FXML
    private void handleSelectMedecin() {
        selectedRole = "MEDECIN";
        activerOngletRole(btnRoleMedecin);
        emailField.setPromptText("medecin@exemple.ci");
        masquerErreur();
    }

    @FXML
    private void handleSelectAdmin() {
        selectedRole = "ADMIN";
        activerOngletRole(btnRoleAdmin);
        emailField.setPromptText("admin@exemple.ci");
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
        masquerErreur();
        AuthDAO.AuthResult auth = authDAO.authentifier(
                emailField.getText(),
                getMotDePasseSaisi(),
                selectedRole
        );
        if (!auth.succes()) {
            afficherErreur(auth.messageErreur());
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main_layout.fxml"));
            Parent root = loader.load();

            MainLayoutController mainController = loader.getController();
            mainController.setRole(selectedRole);
            if (SessionManager.getNomComplet() != null) {
                mainController.mettreAJourNomUtilisateur(SessionManager.getNomComplet());
            }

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
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initOwner(loginButton.getScene().getWindow());
        modal.setTitle("KENEYA — Créer un compte");

        VBox box = new VBox(12.0);
        box.setPrefWidth(480.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label lblTit = new Label("Créer un compte KENEYA");
        lblTit.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("Patient (Individuel)", "Patient (Famille)", "Médecin"));
        cbType.setValue("MEDECIN".equals(selectedRole) ? "Médecin" : "Patient (Individuel)");
        cbType.setMaxWidth(Double.MAX_VALUE);

        TextField tfNom = new TextField(); tfNom.setPromptText("Nom"); tfNom.getStyleClass().add("champ-texte");
        TextField tfPrenom = new TextField(); tfPrenom.setPromptText("Prénom"); tfPrenom.getStyleClass().add("champ-texte");
        TextField tfEmail = new TextField(); tfEmail.setPromptText("nom@exemple.ci"); tfEmail.getStyleClass().add("champ-texte");
        TextField tfTel = new TextField(); tfTel.setPromptText("+225 07 ..."); tfTel.getStyleClass().add("champ-texte");
        PasswordField pfMdp = new PasswordField(); pfMdp.setPromptText("Mot de passe"); pfMdp.getStyleClass().add("champ-texte");

        // Champs Patient
        TextField tfFamille = new TextField(); tfFamille.setPromptText("Ex : Famille Koné"); tfFamille.getStyleClass().add("champ-texte");
        DatePicker dpNaissance = new DatePicker(LocalDate.of(1995, 1, 1));
        dpNaissance.setMaxWidth(Double.MAX_VALUE);
        ComboBox<String> cbSexe = new ComboBox<>(FXCollections.observableArrayList("M", "F"));
        cbSexe.setValue("M");
        ComboBox<String> cbGroupe = new ComboBox<>(FXCollections.observableArrayList("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-"));
        cbGroupe.setValue("O+");

        // Champs Médecin (chargés uniquement depuis la BD)
        List<String> specsDb = authDAO.listerNomsActifs("specialites");
        ComboBox<String> cbSpec = new ComboBox<>(FXCollections.observableArrayList(specsDb));
        cbSpec.setEditable(true);
        if (!specsDb.isEmpty()) {
            cbSpec.setValue(specsDb.get(0));
        } else {
            cbSpec.setPromptText("Saisir une spécialité");
        }
        cbSpec.setMaxWidth(Double.MAX_VALUE);

        TextField tfOrdre = new TextField(); tfOrdre.setPromptText("Ex : ONMCI-2026-200"); tfOrdre.getStyleClass().add("champ-texte");

        List<String> clinDb = authDAO.listerNomsActifs("cliniques");
        ComboBox<String> cbClinique = new ComboBox<>(FXCollections.observableArrayList(clinDb));
        cbClinique.setEditable(true);
        if (!clinDb.isEmpty()) {
            cbClinique.setValue(clinDb.get(0));
        } else {
            cbClinique.setPromptText("Saisir le nom de la clinique");
        }
        cbClinique.setMaxWidth(Double.MAX_VALUE);

        TextField tfVille = new TextField("Abidjan"); tfVille.getStyleClass().add("champ-texte");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.add(new Label("Type de compte :"), 0, 0); grid.add(cbType, 1, 0);
        grid.add(new Label("Nom * :"), 0, 1); grid.add(tfNom, 1, 1);
        grid.add(new Label("Prénom * :"), 0, 2); grid.add(tfPrenom, 1, 2);
        grid.add(new Label("E-mail * :"), 0, 3); grid.add(tfEmail, 1, 3);
        grid.add(new Label("Téléphone * :"), 0, 4); grid.add(tfTel, 1, 4);
        grid.add(new Label("Mot de passe * :"), 0, 5); grid.add(pfMdp, 1, 5);

        VBox specifiqueBox = new VBox(8.0);
        Runnable majSpecifique = () -> {
            specifiqueBox.getChildren().clear();
            if ("Médecin".equals(cbType.getValue())) {
                specifiqueBox.getChildren().addAll(
                        new Label("Spécialité :"), cbSpec,
                        new Label("Numéro d'ordre * :"), tfOrdre,
                        new Label("Clinique :"), cbClinique,
                        new Label("Ville :"), tfVille
                );
            } else {
                HBox rowSg = new HBox(10.0, new Label("Sexe :"), cbSexe, new Label("Groupe sanguin :"), cbGroupe);
                rowSg.setAlignment(Pos.CENTER_LEFT);
                if ("Patient (Famille)".equals(cbType.getValue())) {
                    specifiqueBox.getChildren().addAll(
                            new Label("Nom du foyer familial :"), tfFamille,
                            new Label("Date de naissance :"), dpNaissance,
                            rowSg
                    );
                } else {
                    specifiqueBox.getChildren().addAll(
                            new Label("Date de naissance :"), dpNaissance,
                            rowSg
                    );
                }
            }
            modal.sizeToScene();
        };
        cbType.setOnAction(e -> majSpecifique.run());

        Label lblFeedback = new Label();
        lblFeedback.setWrapText(true);

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button btnAnnuler = new Button("Fermer");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnOk = new Button("Créer le compte");
        btnOk.getStyleClass().add("bouton-primaire");
        btnOk.setOnAction(e -> {
            String nom = tfNom.getText().trim();
            String prenom = tfPrenom.getText().trim();
            String email = tfEmail.getText().trim();
            String tel = tfTel.getText().trim();
            String mdp = pfMdp.getText();
            if (nom.isEmpty() || prenom.isEmpty() || email.isEmpty() || tel.isEmpty() || mdp.isEmpty()) {
                lblFeedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                lblFeedback.setText("Veuillez remplir tous les champs obligatoires (*).");
                return;
            }

            AuthDAO.AuthResult res;
            if ("Médecin".equals(cbType.getValue())) {
                String specVal = cbSpec.getEditor().getText().trim().isEmpty()
                        ? (cbSpec.getValue() == null ? "" : cbSpec.getValue().trim())
                        : cbSpec.getEditor().getText().trim();
                String clinVal = cbClinique.getEditor().getText().trim().isEmpty()
                        ? (cbClinique.getValue() == null ? "" : cbClinique.getValue().trim())
                        : cbClinique.getEditor().getText().trim();
                if (tfOrdre.getText().trim().isEmpty() || specVal.isEmpty() || clinVal.isEmpty()) {
                    lblFeedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                    lblFeedback.setText("Spécialité, clinique et numéro d'ordre sont obligatoires pour un médecin.");
                    return;
                }
                res = authDAO.inscrireMedecin(nom, prenom, email, tel, mdp,
                        specVal, tfOrdre.getText().trim(), clinVal, tfVille.getText().trim());
                if (res.succes()) {
                    lblFeedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                    lblFeedback.setText("✓ Demande médecin enregistrée (en attente de validation Admin).");
                    handleSelectMedecin();
                    emailField.setText(email);
                }
            } else {
                String nomFam = "Patient (Famille)".equals(cbType.getValue())
                        ? (tfFamille.getText().trim().isEmpty() ? "Famille " + nom : tfFamille.getText().trim())
                        : "";
                LocalDate dob = dpNaissance.getValue() != null ? dpNaissance.getValue() : LocalDate.of(1995, 1, 1);
                res = authDAO.inscrirePatient(nom, prenom, email, tel, mdp, nomFam, dob, cbSexe.getValue(), cbGroupe.getValue());
                if (res.succes()) {
                    lblFeedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                    lblFeedback.setText("✓ Compte Patient créé ! Vous pouvez maintenant vous connecter.");
                    handleSelectPatient();
                    emailField.setText(email);
                }
            }
            if (!res.succes()) {
                lblFeedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                lblFeedback.setText(res.messageErreur());
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnOk);
        box.getChildren().addAll(lblTit, grid, specifiqueBox, lblFeedback, actions);
        majSpecifique.run();

        Scene scene = new Scene(box);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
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
        btnOk.setOnAction(e -> {
            String mail = tfMail.getText().trim();
            if (mail.isEmpty()) {
                lblFeedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                lblFeedback.setText("Veuillez saisir votre adresse e-mail.");
                return;
            }
            try {
                if (authDAO.verifierEmailExiste(mail)) {
                    lblFeedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                    lblFeedback.setText("✓ Compte trouvé en base. Contactez l'administrateur pour réinitialiser le mot de passe.");
                } else {
                    lblFeedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                    lblFeedback.setText("Aucun compte associé à cette adresse e-mail dans la base de données.");
                }
            } catch (Exception ex) {
                lblFeedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                lblFeedback.setText("Erreur base de données : " + ex.getMessage());
            }
        });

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