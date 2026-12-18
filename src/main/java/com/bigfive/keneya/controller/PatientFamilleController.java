package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.MedecinChoix;
import com.bigfive.keneya.dao.PatientDAO.MembreFamilleData;
import com.bigfive.keneya.util.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PatientFamilleController {

    private static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final PatientDAO patientDAO = new PatientDAO();

    @FXML private Label medecinAvatarLabel;
    @FXML private Label medecinNomLabel;
    @FXML private Button btnAjouterMembre;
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
        if (btnAjouterMembre != null && SessionManager.getIdFamille() <= 0) {
            btnAjouterMembre.setVisible(false);
            btnAjouterMembre.setManaged(false);
        }
        chargerMedecinReferent();
        chargerMembres();
    }

    private void chargerMedecinReferent() {
        try {
            if (!SessionManager.estPatientActif()) return;
            MedecinChoix ref = patientDAO.chargerMedecinReferent(SessionManager.getIdFamille(), SessionManager.getIdMembre());
            if (ref != null) {
                medecinNomLabel.setText(ref.libelle());
                medecinAvatarLabel.setText(extraireInitiales(ref.nomComplet().replace("Dr.", "").trim()));
            } else {
                medecinNomLabel.setText("Aucun médecin référent défini");
                medecinAvatarLabel.setText("--");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void chargerMembres() {
        membres.clear();
        try {
            if (SessionManager.estPatientActif()) {
                for (MembreFamilleData d : patientDAO.listerMembresFamille(SessionManager.getIdFamille(), SessionManager.getIdMembre())) {
                    membres.add(new MembreFamille(
                            d,
                            d.initiales(),
                            d.nomComplet(),
                            d.age(),
                            d.lienParente(),
                            d.dateNaissanceFr(),
                            d.sexeUi(),
                            d.groupeSanguin(),
                            d.contact(),
                            "Accès géré par " + (SessionManager.getNomComplet() != null ? SessionManager.getNomComplet() : "le responsable familial")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!membres.isEmpty()) {
            selectionnerMembre(membres.get(0));
        } else {
            rafraichirListeMembres();
        }
    }

    private String extraireInitiales(String nom) {
        String clean = nom == null ? "" : nom.trim();
        if (clean.isEmpty()) return "KN";
        String[] parts = clean.split("\\s+");
        return parts.length >= 2
                ? ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase()
                : clean.substring(0, Math.min(2, clean.length())).toUpperCase();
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
        Map<String, MedecinChoix> medecinsMap = new LinkedHashMap<>();
        try {
            for (MedecinChoix m : patientDAO.listerMedecinsValides()) {
                medecinsMap.put(m.libelle(), m);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (medecinsMap.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "Aucun médecin validé disponible dans la base de données.").showAndWait();
            return;
        }

        List<String> medecins = new ArrayList<>(medecinsMap.keySet());
        String defaut = medecins.contains(medecinNomLabel.getText()) ? medecinNomLabel.getText() : medecins.get(0);

        ChoiceDialog<String> dialog = new ChoiceDialog<>(defaut, medecins);
        dialog.setTitle("KENEYA — Médecin référent");
        dialog.setHeaderText("Choisir le médecin de famille référent");
        dialog.setContentText("Praticien :");

        Optional<String> choix = dialog.showAndWait();
        choix.ifPresent(nom -> {
            MedecinChoix m = medecinsMap.get(nom);
            if (m != null && SessionManager.estPatientActif()) {
                try {
                    patientDAO.affecterMedecinReferent(SessionManager.getIdFamille(), SessionManager.getIdMembre(), m.idMedecin());
                    chargerMedecinReferent();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    new Alert(Alert.AlertType.ERROR, "Erreur affectation médecin : " + ex.getMessage(), ButtonType.OK).showAndWait();
                }
            }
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
                String dob = dobField.getText().trim().isEmpty() ? "01/01/2018" : dobField.getText().trim();
                LocalDate dateNaiss;
                try {
                    dateNaiss = LocalDate.parse(dob, DATE_FR);
                } catch (Exception ex) {
                    dateNaiss = LocalDate.of(2018, 1, 1);
                }
                try {
                    if (SessionManager.getIdFamille() > 0) {
                        patientDAO.ajouterMembreFamille(
                                SessionManager.getIdFamille(),
                                nom,
                                dateNaiss,
                                sexeCombo.getValue(),
                                sangCombo.getValue(),
                                lienCombo.getValue()
                        );
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    new Alert(Alert.AlertType.ERROR, "Erreur ajout membre : " + ex.getMessage(), ButtonType.OK).showAndWait();
                    return null;
                }
                return new MembreFamille(null, extraireInitiales(nom), nom, ageField.getText().trim(), lienCombo.getValue(),
                        dob, sexeCombo.getValue(), sangCombo.getValue(), contactField.getText().trim(), "");
            }
            return null;
        });

        Optional<MembreFamille> resultat = dialog.showAndWait();
        resultat.ifPresent(nouveau -> chargerMembres());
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
            LocalDate nouvelleDob = membreSelectionne.data != null ? membreSelectionne.data.dateNaissance() : LocalDate.of(1990, 1, 1);
            try {
                nouvelleDob = LocalDate.parse(dobField.getText().trim(), DATE_FR);
            } catch (Exception ignored) {}

            try {
                if (membreSelectionne.data != null) {
                    patientDAO.modifierMembreFamille(membreSelectionne.data, nouvelleDob, sangCombo.getValue());
                    chargerMembres();
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Erreur modification : " + ex.getMessage(), ButtonType.OK).showAndWait();
            }
        }
    }

    @FXML
    private void handleArchiverMembre() {
        if (membreSelectionne == null) return;
        if ("Responsable familial".equalsIgnoreCase(membreSelectionne.lienParente)
                || "Chef de famille".equalsIgnoreCase(membreSelectionne.lienParente)) {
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
            try {
                if (membreSelectionne.data != null) {
                    patientDAO.supprimerMembreFamille(membreSelectionne.data.idMembre());
                }
                chargerMembres();
            } catch (Exception ex) {
                ex.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Erreur suppression : " + ex.getMessage(), ButtonType.OK).showAndWait();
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
        final MembreFamilleData data;
        String initiales;
        String nomComplet;
        String age;
        String lienParente;
        String dateNaissance;
        String sexe;
        String groupeSanguin;
        String contact;
        String autorisation;

        MembreFamille(MembreFamilleData data, String initiales, String nomComplet, String age, String lienParente,
                      String dateNaissance, String sexe, String groupeSanguin,
                      String contact, String autorisation) {
            this.data = data;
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