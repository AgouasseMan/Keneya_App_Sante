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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class PatientRendezVousController {

    @FXML private Button tabTous;
    @FXML private Button tabAvenir;
    @FXML private Button tabTermines;
    @FXML private Button tabAnnules;
    @FXML private TextField searchRdvField;
    @FXML private ComboBox<String> membreFilterCombo;

    @FXML private TableView<RdvPatientItem> rdvTable;
    @FXML private TableColumn<RdvPatientItem, String> colDateHeure;
    @FXML private TableColumn<RdvPatientItem, String> colMembre;
    @FXML private TableColumn<RdvPatientItem, String> colMedecin;
    @FXML private TableColumn<RdvPatientItem, String> colSpecialite;
    @FXML private TableColumn<RdvPatientItem, String> colClinique;
    @FXML private TableColumn<RdvPatientItem, String> colStatut;
    @FXML private TableColumn<RdvPatientItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final ObservableList<RdvPatientItem> tousLesRdv = FXCollections.observableArrayList();
    private String filtreStatut = "TOUS";

    @FXML
    public void initialize() {
        membreFilterCombo.setItems(FXCollections.observableArrayList("Tous les membres", "Jean Koné", "Mariam Koné", "Aya Koné", "Kévin Bamba"));
        membreFilterCombo.setValue("Tous les membres");

        colDateHeure.setCellValueFactory(d -> d.getValue().dateHeureProperty());
        colMembre.setCellValueFactory(d -> d.getValue().membreProperty());
        colMedecin.setCellValueFactory(d -> d.getValue().medecinProperty());
        colSpecialite.setCellValueFactory(d -> d.getValue().specialiteProperty());
        colClinique.setCellValueFactory(d -> d.getValue().cliniqueProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) { setGraphic(null); return; }
                Label badge = new Label(statut);
                if ("Terminé".equalsIgnoreCase(statut)) badge.getStyleClass().add("badge-valide");
                else if ("Annulé".equalsIgnoreCase(statut)) badge.getStyleClass().add("badge-refuse");
                else badge.getStyleClass().add("badge-attente");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnDetails = new Button("Détails");
            private final Button btnAnnuler = new Button("Annuler");

            {
                btnDetails.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #334155; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 8px; -fx-cursor: hand;");
                btnAnnuler.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 8px; -fx-cursor: hand;");

                btnDetails.setOnAction(e -> ouvrirDetailRdv(getTableView().getItems().get(getIndex())));
                btnAnnuler.setOnAction(e -> {
                    getTableView().getItems().get(getIndex()).setStatut("Annulé");
                    appliquerFiltres();
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    RdvPatientItem r = getTableView().getItems().get(getIndex());
                    boolean avenir = "À venir".equalsIgnoreCase(r.getStatut());
                    btnAnnuler.setVisible(avenir);
                    btnAnnuler.setManaged(avenir);
                    HBox box = new HBox(6.0, btnDetails, btnAnnuler);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                }
            }
        });

        tousLesRdv.addAll(
                new RdvPatientItem("18/12/2026 · 10h30", "Aya Koné", "Dr. Yao Kouassi", "Pédiatrie", "Polyclinique PISAM", "À venir", "Contrôle croissance"),
                new RdvPatientItem("22/12/2026 · 15h00", "Jean Koné", "Dr. Aïcha Traoré", "Cardiologie", "Clinique Farah", "À venir", "Suivi tensionnel"),
                new RdvPatientItem("10/12/2026 · 09h00", "Kévin Bamba", "Dr. Yao Kouassi", "Pédiatrie", "Polyclinique PISAM", "Terminé", "Consultation fièvre")
        );

        if (searchRdvField != null) {
            searchRdvField.textProperty().addListener((obs, ancienVal, nouveauVal) -> appliquerFiltres());
        }
        membreFilterCombo.setOnAction(e -> appliquerFiltres());
        appliquerFiltres();
    }

    @FXML private void filtrerTous() { filtreStatut = "TOUS"; activerOnglet(tabTous); appliquerFiltres(); }
    @FXML private void filtrerAvenir() { filtreStatut = "À venir"; activerOnglet(tabAvenir); appliquerFiltres(); }
    @FXML private void filtrerTermines() { filtreStatut = "Terminé"; activerOnglet(tabTermines); appliquerFiltres(); }
    @FXML private void filtrerAnnules() { filtreStatut = "Annulé"; activerOnglet(tabAnnules); appliquerFiltres(); }

    private void activerOnglet(Button actif) {
        for (Button b : List.of(tabTous, tabAvenir, tabTermines, tabAnnules)) {
            b.getStyleClass().removeAll("onglet-role", "onglet-role-actif");
            b.getStyleClass().add(b == actif ? "onglet-role-actif" : "onglet-role");
        }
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
        String membre = membreFilterCombo.getValue();
        String recherche = (searchRdvField != null) ? normaliser(searchRdvField.getText()) : "";

        List<RdvPatientItem> filtres = tousLesRdv.stream()
                .filter(r -> "TOUS".equals(filtreStatut) || normaliser(r.getStatut()).equals(normaliser(filtreStatut)))
                .filter(r -> membre == null || "Tous les membres".equals(membre) || normaliser(r.getMembre()).equals(normaliser(membre)))
                .filter(r -> recherche.isEmpty()
                        || normaliser(r.getMembre()).contains(recherche)
                        || normaliser(r.getMedecin()).contains(recherche)
                        || normaliser(r.getSpecialite()).contains(recherche)
                        || normaliser(r.getClinique()).contains(recherche)
                        || normaliser(r.getDateHeure()).contains(recherche)
                        || normaliser(r.getStatut()).contains(recherche)
                        || normaliser(r.motif).contains(recherche))
                .collect(Collectors.toList());

        PaginationHelper.paginer(rdvTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    @FXML
    private void handleNouveauRdv() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (rdvTable.getScene() != null) modal.initOwner(rdvTable.getScene().getWindow());
        modal.setTitle("KENEYA — Prendre un rendez-vous");

        VBox box = new VBox(12.0);
        box.setPrefWidth(430.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Nouveau rendez-vous médical");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        ComboBox<String> cbMembre = new ComboBox<>(FXCollections.observableArrayList("Jean Koné", "Mariam Koné", "Aya Koné", "Kévin Bamba"));
        cbMembre.setValue("Aya Koné");
        cbMembre.setMaxWidth(Double.MAX_VALUE);
        cbMembre.setPrefHeight(36.0);

        ComboBox<String> cbMedecin = new ComboBox<>(FXCollections.observableArrayList(
                "Dr. Yao Kouassi — Pédiatrie",
                "Dr. Aïcha Traoré — Cardiologie",
                "Dr. Fatou Bamba — Gynécologie"
        ));
        cbMedecin.setValue("Dr. Yao Kouassi — Pédiatrie");
        cbMedecin.setMaxWidth(Double.MAX_VALUE);
        cbMedecin.setPrefHeight(36.0);

        DatePicker dpDate = new DatePicker();
        dpDate.setMaxWidth(Double.MAX_VALUE);
        dpDate.setPrefHeight(36.0);

        ComboBox<String> cbHeure = new ComboBox<>(FXCollections.observableArrayList("09h00", "10h30", "14h00", "15h30", "17h00"));
        cbHeure.setValue("10h30");
        cbHeure.setMaxWidth(Double.MAX_VALUE);
        cbHeure.setPrefHeight(36.0);

        TextField tfMotif = new TextField();
        tfMotif.setPromptText("Motif de la consultation");
        tfMotif.setPrefHeight(36.0);
        tfMotif.getStyleClass().add("champ-texte");

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button("Confirmer le rendez-vous");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            String dStr = (dpDate.getValue() != null)
                    ? dpDate.getValue().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    : "20/12/2026";
            String[] parts = cbMedecin.getValue().split(" — ");
            tousLesRdv.add(0, new RdvPatientItem(
                    dStr + " · " + cbHeure.getValue(),
                    cbMembre.getValue(),
                    parts[0],
                    parts.length > 1 ? parts[1] : "Médecine générale",
                    "Polyclinique PISAM",
                    "À venir",
                    tfMotif.getText().trim().isEmpty() ? "Consultation" : tfMotif.getText().trim()
            ));
            appliquerFiltres();
            modal.close();
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Membre concerné"), cbMembre,
                new Label("Praticien"), cbMedecin,
                new Label("Date souhaitée"), dpDate,
                new Label("Créneau horaire"), cbHeure,
                new Label("Motif"), tfMotif,
                actions
        );

        Scene scene = new Scene(box);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    private void ouvrirDetailRdv(RdvPatientItem r) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (rdvTable.getScene() != null) modal.initOwner(rdvTable.getScene().getWindow());
        modal.setTitle("KENEYA — Détails du rendez-vous");

        VBox box = new VBox(14.0);
        box.setPrefWidth(410.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Rendez-vous du " + r.getDateHeure());
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        VBox infos = new VBox(8.0);
        infos.setPadding(new Insets(14.0));
        infos.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        infos.getChildren().addAll(
                new Label("Patient : " + r.getMembre()),
                new Label("Médecin : " + r.getMedecin() + " (" + r.getSpecialite() + ")"),
                new Label("Établissement : " + r.getClinique()),
                new Label("Motif : " + r.motif),
                new Label("Statut : " + r.getStatut())
        );

        HBox actions = new HBox();
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-primaire");
        btnFermer.setOnAction(e -> modal.close());
        actions.getChildren().add(btnFermer);

        box.getChildren().addAll(titre, infos, actions);
        Scene scene = new Scene(box);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    public static class RdvPatientItem {
        private final SimpleStringProperty dateHeure, membre, medecin, specialite, clinique, statut;
        final String motif;

        public RdvPatientItem(String dateHeure, String membre, String medecin, String specialite, String clinique, String statut, String motif) {
            this.dateHeure = new SimpleStringProperty(dateHeure);
            this.membre = new SimpleStringProperty(membre);
            this.medecin = new SimpleStringProperty(medecin);
            this.specialite = new SimpleStringProperty(specialite);
            this.clinique = new SimpleStringProperty(clinique);
            this.statut = new SimpleStringProperty(statut);
            this.motif = motif;
        }

        public String getDateHeure() { return dateHeure.get(); }
        public String getMembre() { return membre.get(); }
        public String getMedecin() { return medecin.get(); }
        public String getSpecialite() { return specialite.get(); }
        public String getClinique() { return clinique.get(); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { this.statut.set(s); }

        public SimpleStringProperty dateHeureProperty() { return dateHeure; }
        public SimpleStringProperty membreProperty() { return membre; }
        public SimpleStringProperty medecinProperty() { return medecin; }
        public SimpleStringProperty specialiteProperty() { return specialite; }
        public SimpleStringProperty cliniqueProperty() { return clinique; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}