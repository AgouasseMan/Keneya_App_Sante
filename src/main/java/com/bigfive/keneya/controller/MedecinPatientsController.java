package com.bigfive.keneya.controller;

import com.bigfive.keneya.util.PaginationHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class MedecinPatientsController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> groupeSanguinFilterCombo;
    @FXML private ComboBox<String> statutFilterCombo;
    @FXML private Label feedbackLabel;

    @FXML private TableView<PatientMedecinItem> patientsTable;
    @FXML private TableColumn<PatientMedecinItem, String> colNom;
    @FXML private TableColumn<PatientMedecinItem, String> colAgeSexe;
    @FXML private TableColumn<PatientMedecinItem, String> colGroupe;
    @FXML private TableColumn<PatientMedecinItem, String> colTelephone;
    @FXML private TableColumn<PatientMedecinItem, String> colDerniereVisite;
    @FXML private TableColumn<PatientMedecinItem, String> colStatut;
    @FXML private TableColumn<PatientMedecinItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final ObservableList<PatientMedecinItem> tousLesPatients = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        groupeSanguinFilterCombo.setItems(FXCollections.observableArrayList(
                "Tous les groupes", "O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-"
        ));
        groupeSanguinFilterCombo.setValue("Tous les groupes");

        statutFilterCombo.setItems(FXCollections.observableArrayList(
                "Tous les suivis", "Régulier", "À surveiller"
        ));
        statutFilterCombo.setValue("Tous les suivis");

        colNom.setCellValueFactory(d -> d.getValue().nomProperty());
        colAgeSexe.setCellValueFactory(d -> d.getValue().ageSexeProperty());
        colGroupe.setCellValueFactory(d -> d.getValue().groupeProperty());
        colTelephone.setCellValueFactory(d -> d.getValue().telephoneProperty());
        colDerniereVisite.setCellValueFactory(d -> d.getValue().derniereVisiteProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colNom.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String nom, boolean empty) {
                super.updateItem(nom, empty);
                if (empty || nom == null) { setText(null); return; }
                setText(nom);
                setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
            }
        });

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) { setGraphic(null); return; }
                Label badge = new Label(statut);
                badge.getStyleClass().add("Régulier".equalsIgnoreCase(statut) ? "badge-valide" : "badge-attente");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnDossier = new Button("Dossier");
            private final Button btnAlerte = new Button("Suivi");

            {
                btnDossier.getStyleClass().add("bouton-secondaire");
                btnDossier.setStyle("-fx-padding: 4px 10px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnAlerte.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E3A8A; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 10px; -fx-cursor: hand;");

                btnDossier.setOnAction(e -> ouvrirDossierPatient(getTableView().getItems().get(getIndex())));
                btnAlerte.setOnAction(e -> {
                    PatientMedecinItem p = getTableView().getItems().get(getIndex());
                    p.setStatut("Régulier".equalsIgnoreCase(p.getStatut()) ? "À surveiller" : "Régulier");
                    feedbackLabel.setText("✓ Niveau de suivi mis à jour pour " + p.getNom());
                    appliquerFiltres();
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    HBox box = new HBox(6.0, btnDossier, btnAlerte);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                }
            }
        });

        tousLesPatients.addAll(
                new PatientMedecinItem("Aya Koné", "6 ans · F", "O+", "+225 07 08 09 10 11", "15/12/2026", "Régulier", "Aucune allergie connue", "Famille Koné"),
                new PatientMedecinItem("Kévin Bamba", "9 ans · M", "A+", "+225 05 44 33 22 11", "10/12/2026", "À surveiller", "Asthme léger saisonnier", "Famille Bamba"),
                new PatientMedecinItem("Léa Yapi", "4 ans · F", "B+", "+225 01 22 33 44 55", "02/12/2026", "Régulier", "Carnet vaccinal à jour", "Famille Yapi"),
                new PatientMedecinItem("Jean Koné", "38 ans · M", "O+", "+225 07 08 09 10 11", "28/11/2026", "Régulier", "Contrôle tensionnel annuel", "Famille Koné")
        );

        if (searchField != null) {
            searchField.textProperty().addListener((obs, o, n) -> appliquerFiltres());
        }
        groupeSanguinFilterCombo.setOnAction(e -> appliquerFiltres());
        statutFilterCombo.setOnAction(e -> appliquerFiltres());

        appliquerFiltres();
    }

    private String normaliser(String texte) {
        if (texte == null) {
            return "";
        }
        return Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .trim();
    }

    private void appliquerFiltres() {
        String q = (searchField != null) ? normaliser(searchField.getText()) : "";
        String groupe = groupeSanguinFilterCombo.getValue();
        String statut = statutFilterCombo.getValue();

        List<PatientMedecinItem> filtres = tousLesPatients.stream()
                .filter(p -> q.isEmpty()
                        || normaliser(p.getNom()).contains(q)
                        || normaliser(p.getTelephone()).contains(q)
                        || normaliser(p.getAgeSexe()).contains(q)
                        || normaliser(p.getGroupe()).contains(q)
                        || normaliser(p.getDerniereVisite()).contains(q)
                        || normaliser(p.getStatut()).contains(q)
                        || normaliser(p.notes).contains(q)
                        || normaliser(p.foyer).contains(q))
                .filter(p -> groupe == null
                        || "Tous les groupes".equals(groupe)
                        || normaliser(p.getGroupe()).equals(normaliser(groupe)))
                .filter(p -> statut == null
                        || "Tous les suivis".equals(statut)
                        || normaliser(p.getStatut()).equals(normaliser(statut)))
                .collect(Collectors.toList());

        PaginationHelper.paginer(patientsTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    @FXML
    private void handleNouveauPatient() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (patientsTable.getScene() != null) modal.initOwner(patientsTable.getScene().getWindow());
        modal.setTitle("KENEYA — Ajouter un patient");

        VBox box = new VBox(12.0);
        box.setPrefWidth(430.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Enregistrer un nouveau patient");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        TextField tfNom = creerChamp("Nom et prénom du patient");
        TextField tfAgeSexe = creerChamp("Ex : 7 ans · F");
        TextField tfTel = creerChamp("+225 07 ...");
        TextField tfNotes = creerChamp("Allergies ou antécédents notables");

        ComboBox<String> cbGroupe = new ComboBox<>(FXCollections.observableArrayList("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-"));
        cbGroupe.setValue("O+");
        cbGroupe.setMaxWidth(Double.MAX_VALUE);
        cbGroupe.setPrefHeight(36.0);

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button("Enregistrer");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            String n = tfNom.getText().trim();
            if (!n.isEmpty()) {
                String auj = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                tousLesPatients.add(0, new PatientMedecinItem(
                        n,
                        tfAgeSexe.getText().trim().isEmpty() ? "Non précisé" : tfAgeSexe.getText().trim(),
                        cbGroupe.getValue(),
                        tfTel.getText().trim(),
                        auj,
                        "Régulier",
                        tfNotes.getText().trim().isEmpty() ? "Aucun antécédent signalé" : tfNotes.getText().trim(),
                        "Foyer " + n
                ));
                feedbackLabel.setText("✓ Patient « " + n + " » ajouté à la patientèle");
                appliquerFiltres();
                modal.close();
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Nom complet"), tfNom,
                new Label("Âge et sexe"), tfAgeSexe,
                new Label("Groupe sanguin"), cbGroupe,
                new Label("Téléphone tuteur / patient"), tfTel,
                new Label("Notes médicales"), tfNotes,
                actions
        );

        afficherModal(modal, box);
    }

    private void ouvrirDossierPatient(PatientMedecinItem p) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (patientsTable.getScene() != null) modal.initOwner(patientsTable.getScene().getWindow());
        modal.setTitle("KENEYA — Dossier médical : " + p.getNom());

        VBox box = new VBox(14.0);
        box.setPrefWidth(450.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label(p.getNom() + " (" + p.getAgeSexe() + ")");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        VBox infos = new VBox(8.0);
        infos.setPadding(new Insets(14.0));
        infos.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        Label notes = new Label("Observations cliniques : " + p.notes);
        notes.setWrapText(true);
        infos.getChildren().addAll(
                new Label("Groupe sanguin : " + p.getGroupe()),
                new Label("Rattachement : " + p.foyer),
                new Label("Contact : " + p.getTelephone()),
                new Label("Dernière consultation : " + p.getDerniereVisite()),
                new Label("Niveau de suivi : " + p.getStatut()),
                notes
        );

        HBox actions = new HBox();
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-primaire");
        btnFermer.setOnAction(e -> modal.close());
        actions.getChildren().add(btnFermer);

        box.getChildren().addAll(titre, infos, actions);
        afficherModal(modal, box);
    }

    private void afficherModal(Stage modal, VBox content) {
        Scene scene = new Scene(content);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    private TextField creerChamp(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefHeight(36.0);
        tf.getStyleClass().add("champ-texte");
        return tf;
    }

    public static class PatientMedecinItem {
        private final SimpleStringProperty nom, ageSexe, groupe, telephone, derniereVisite, statut;
        final String notes, foyer;

        public PatientMedecinItem(String nom, String ageSexe, String groupe, String telephone, String derniereVisite, String statut, String notes, String foyer) {
            this.nom = new SimpleStringProperty(nom);
            this.ageSexe = new SimpleStringProperty(ageSexe);
            this.groupe = new SimpleStringProperty(groupe);
            this.telephone = new SimpleStringProperty(telephone);
            this.derniereVisite = new SimpleStringProperty(derniereVisite);
            this.statut = new SimpleStringProperty(statut);
            this.notes = notes;
            this.foyer = foyer;
        }

        public String getNom() { return nom.get(); }
        public String getAgeSexe() { return ageSexe.get(); }
        public String getGroupe() { return groupe.get(); }
        public String getTelephone() { return telephone.get(); }
        public String getDerniereVisite() { return derniereVisite.get(); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { this.statut.set(s); }

        public SimpleStringProperty nomProperty() { return nom; }
        public SimpleStringProperty ageSexeProperty() { return ageSexe; }
        public SimpleStringProperty groupeProperty() { return groupe; }
        public SimpleStringProperty telephoneProperty() { return telephone; }
        public SimpleStringProperty derniereVisiteProperty() { return derniereVisite; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}