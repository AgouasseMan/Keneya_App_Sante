package com.bigfive.keneya.controller;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PatientFamilleController {

    @FXML private Label medecinAvatarLabel;
    @FXML private Label medecinNomLabel;
    @FXML private VBox membresListContainer;

    @FXML private Label detailAvatarLabel;
    @FXML private Label detailNomLabel;
    @FXML private Label detailRoleLabel;
    @FXML private Label detailDateNaissanceLabel;
    @FXML private Label detailSexeLabel;
    @FXML private Label detailGroupeSanguinLabel;
    @FXML private Label detailContactLabel;
    @FXML private Label detailAutorisationLabel;

    private final List<MembreFamille> membres = new ArrayList<>();
    private MembreFamille membreSelectionne;

    @FXML
    public void initialize() {
        membres.add(new MembreFamille("JK", "Jean Koné", "38 ans", "Responsable familial",
                "14/03/1986", "Masculin", "O+", "+225 07 08 09 10 11",
                "Accès autorisé au responsable familial"));

        membres.add(new MembreFamille("MK", "Mariam Koné", "34 ans", "Conjointe",
                "22/08/1990", "Féminin", "A+", "+225 05 44 33 22 11",
                "Accès partagé avec le responsable familial"));

        membres.add(new MembreFamille("AK", "Aya Koné", "4 ans", "Fille",
                "10/05/2020", "Féminin", "O+", "Rattachée au responsable familial",
                "Accès géré par Jean Koné (Responsable familial)"));

        membres.add(new MembreFamille("KK", "Kévin Koné", "1 an", "Fils",
                "18/01/2023", "Masculin", "A+", "Rattaché au responsable familial",
                "Accès géré par Jean Koné (Responsable familial)"));

        selectionnerMembre(membres.get(0));
    }

    private void selectionnerMembre(MembreFamille membre) {
        this.membreSelectionne = membre;
        rafraichirListeMembres();
        afficherDetailsMembre(membre);
    }

    private void rafraichirListeMembres() {
        membresListContainer.getChildren().clear();

        for (MembreFamille m : membres) {
            boolean estActif = (m == membreSelectionne);

            HBox carte = new HBox(12.0);
            carte.setAlignment(Pos.CENTER_LEFT);
            carte.setPadding(new Insets(11.0, 14.0, 11.0, 14.0));

            if (estActif) {
                carte.setStyle("-fx-background-color: #EFF6FF; -fx-border-color: #93C5FD; " +
                        "-fx-border-width: 1px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;");
            } else {
                carte.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; " +
                        "-fx-border-width: 1px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-cursor: hand;");
            }

            StackPane avatar = new StackPane();
            avatar.setMinSize(36.0, 36.0);
            avatar.setMaxSize(36.0, 36.0);
            avatar.setStyle(estActif
                    ? "-fx-background-color: #DBEAFE; -fx-background-radius: 18px;"
                    : "-fx-background-color: #E2E8F0; -fx-background-radius: 18px;");

            Label lblInitiales = new Label(m.initiales);
            lblInitiales.setStyle(estActif
                    ? "-fx-text-fill: #1E3A8A; -fx-font-weight: bold; -fx-font-size: 12px;"
                    : "-fx-text-fill: #475569; -fx-font-weight: bold; -fx-font-size: 12px;");
            avatar.getChildren().add(lblInitiales);

            VBox infos = new VBox(2.0);
            HBox.setHgrow(infos, Priority.ALWAYS);

            Label lblNom = new Label(m.nomComplet);
            lblNom.setStyle(estActif
                    ? "-fx-text-fill: #1E3A8A; -fx-font-weight: bold; -fx-font-size: 13px;"
                    : "-fx-text-fill: #1E293B; -fx-font-weight: bold; -fx-font-size: 13px;");

            Label lblSousTitre = new Label(m.age + " · " + m.lienParente);
            lblSousTitre.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");

            infos.getChildren().addAll(lblNom, lblSousTitre);

            Label chevron = new Label("›");
            chevron.setStyle(estActif
                    ? "-fx-text-fill: #1E3A8A; -fx-font-size: 18px; -fx-font-weight: bold;"
                    : "-fx-text-fill: #94A3B8; -fx-font-size: 18px;");

            carte.getChildren().addAll(avatar, infos, chevron);
            carte.setOnMouseClicked(e -> selectionnerMembre(m));

            membresListContainer.getChildren().add(carte);
        }
    }

    private void afficherDetailsMembre(MembreFamille m) {
        if (m == null) return;
        detailAvatarLabel.setText(m.initiales);
        detailNomLabel.setText(m.nomComplet);
        detailRoleLabel.setText(m.lienParente);
        detailDateNaissanceLabel.setText(m.dateNaissance);
        detailSexeLabel.setText(m.sexe);
        detailGroupeSanguinLabel.setText(m.groupeSanguin);
        detailContactLabel.setText(m.contact);
        detailAutorisationLabel.setText(m.autorisation);
    }

    @FXML
    private void handleChangerMedecin() {
        List<String> medecins = List.of(
                "Dr. Brou Koffi — Médecin généraliste",
                "Dr. Yao Kouassi — Pédiatre",
                "Dr. Aïcha Traoré — Cardiologue",
                "Dr. Koffi Mensah — Médecin de famille"
        );

        ChoiceDialog<String> dialog = new ChoiceDialog<>(medecinNomLabel.getText(), medecins);
        dialog.setTitle("KENEYA — Médecin référent");
        dialog.setHeaderText("Choisir le médecin de famille référent");
        dialog.setContentText("Praticien :");

        Optional<String> choix = dialog.showAndWait();
        choix.ifPresent(nom -> {
            medecinNomLabel.setText(nom);
            if (nom.contains("Yao Kouassi")) medecinAvatarLabel.setText("YK");
            else if (nom.contains("Aïcha Traoré")) medecinAvatarLabel.setText("AT");
            else if (nom.contains("Koffi Mensah")) medecinAvatarLabel.setText("KM");
            else medecinAvatarLabel.setText("BK");
        });
    }

    @FXML
    private void handleAjouterMembre() {
        Dialog<MembreFamille> dialog = new Dialog<>();
        dialog.setTitle("KENEYA — Nouveau membre");
        dialog.setHeaderText("Ajouter un membre au foyer familial");

        ButtonType btnValider = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnValider, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField nomField = new TextField();
        nomField.setPromptText("Ex: Fatou Koné");

        TextField ageField = new TextField();
        ageField.setPromptText("Ex: 8 ans");

        ComboBox<String> lienCombo = new ComboBox<>();
        lienCombo.getItems().addAll("Conjoint(e)", "Fille", "Fils", "Parent", "Autre membre");
        lienCombo.setValue("Fille");

        TextField dobField = new TextField();
        dobField.setPromptText("JJ/MM/AAAA");

        ComboBox<String> sexeCombo = new ComboBox<>();
        sexeCombo.getItems().addAll("Féminin", "Masculin");
        sexeCombo.setValue("Féminin");

        ComboBox<String> sangCombo = new ComboBox<>();
        sangCombo.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        sangCombo.setValue("O+");

        TextField contactField = new TextField();
        contactField.setPromptText("+225 07 ...");

        grid.add(new Label("Nom complet * :"), 0, 0); grid.add(nomField, 1, 0);
        grid.add(new Label("Âge * :"), 0, 1); grid.add(ageField, 1, 1);
        grid.add(new Label("Lien de parenté :"), 0, 2); grid.add(lienCombo, 1, 2);
        grid.add(new Label("Date de naissance :"), 0, 3); grid.add(dobField, 1, 3);
        grid.add(new Label("Sexe :"), 0, 4); grid.add(sexeCombo, 1, 4);
        grid.add(new Label("Groupe sanguin :"), 0, 5); grid.add(sangCombo, 1, 5);
        grid.add(new Label("Contact :"), 0, 6); grid.add(contactField, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == btnValider && !nomField.getText().trim().isEmpty()) {
                String nom = nomField.getText().trim();
                String[] parts = nom.split("\\s+");
                String init = parts.length >= 2
                        ? ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase()
                        : nom.substring(0, Math.min(2, nom.length())).toUpperCase();

                String age = ageField.getText().trim().isEmpty() ? "N/A" : ageField.getText().trim();
                String dob = dobField.getText().trim().isEmpty() ? "01/01/2018" : dobField.getText().trim();
                String contact = contactField.getText().trim().isEmpty() ? "Rattaché au responsable familial" : contactField.getText().trim();

                return new MembreFamille(init, nom, age, lienCombo.getValue(),
                        dob, sexeCombo.getValue(), sangCombo.getValue(), contact,
                        "Accès géré par Jean Koné (Responsable familial)");
            }
            return null;
        });

        Optional<MembreFamille> resultat = dialog.showAndWait();
        resultat.ifPresent(nouveau -> {
            membres.add(nouveau);
            selectionnerMembre(nouveau);
        });
    }

    @FXML
    private void handleModifierMembre() {
        if (membreSelectionne == null) return;

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("KENEYA — Modifier le profil");
        dialog.setHeaderText("Modifier les informations de " + membreSelectionne.nomComplet);

        ButtonType btnSave = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSave, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField dobField = new TextField(membreSelectionne.dateNaissance);
        ComboBox<String> sangCombo = new ComboBox<>();
        sangCombo.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        sangCombo.setValue(membreSelectionne.groupeSanguin);
        TextField contactField = new TextField(membreSelectionne.contact);

        grid.add(new Label("Date de naissance :"), 0, 0); grid.add(dobField, 1, 0);
        grid.add(new Label("Groupe sanguin :"), 0, 1); grid.add(sangCombo, 1, 1);
        grid.add(new Label("Contact :"), 0, 2); grid.add(contactField, 1, 2);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> btn == btnSave);

        if (dialog.showAndWait().orElse(false)) {
            membreSelectionne.dateNaissance = dobField.getText().trim();
            membreSelectionne.groupeSanguin = sangCombo.getValue();
            membreSelectionne.contact = contactField.getText().trim();
            afficherDetailsMembre(membreSelectionne);
        }
    }

    @FXML
    private void handleArchiverMembre() {
        if (membreSelectionne == null) return;
        if ("Responsable familial".equalsIgnoreCase(membreSelectionne.lienParente)) {
            Alert info = new Alert(Alert.AlertType.WARNING);
            info.setTitle("KENEYA — Action impossible");
            info.setHeaderText("Responsable familial principal");
            info.setContentText("Le responsable principal du foyer ne peut pas être archivé.");
            info.showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("KENEYA — Archiver un membre");
        confirm.setHeaderText("Archiver le dossier de " + membreSelectionne.nomComplet + " ?");
        confirm.setContentText("Le membre sera retiré de la liste active du foyer.");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            membres.remove(membreSelectionne);
            if (!membres.isEmpty()) {
                selectionnerMembre(membres.get(0));
            }
        }
    }

    @FXML
    private void handleGererAutorisations() {
        if (membreSelectionne == null) return;

        List<String> niveaux = List.of(
                "Accès autorisé au responsable familial",
                "Accès partagé avec le médecin référent",
                "Accès restreint (lecture seule)"
        );

        ChoiceDialog<String> dialog = new ChoiceDialog<>(membreSelectionne.autorisation, niveaux);
        dialog.setTitle("KENEYA — Autorisations médicales");
        dialog.setHeaderText("Dossier médical de " + membreSelectionne.nomComplet);
        dialog.setContentText("Niveau d'accès :");

        dialog.showAndWait().ifPresent(nouveauNiveau -> {
            membreSelectionne.autorisation = nouveauNiveau;
            afficherDetailsMembre(membreSelectionne);
        });
    }

    private static class MembreFamille {
        String initiales;
        String nomComplet;
        String age;
        String lienParente;
        String dateNaissance;
        String sexe;
        String groupeSanguin;
        String contact;
        String autorisation;

        MembreFamille(String initiales, String nomComplet, String age, String lienParente,
                      String dateNaissance, String sexe, String groupeSanguin,
                      String contact, String autorisation) {
            this.initiales = initiales;
            this.nomComplet = nomComplet;
            this.age = age;
            this.lienParente = lienParente;
            this.dateNaissance = dateNaissance;
            this.sexe = sexe;
            this.groupeSanguin = groupeSanguin;
            this.contact = contact;
            this.autorisation = autorisation;
        }
    }
}