package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.MedecinDAO.PatientChoix;
import com.bigfive.keneya.service.RendezVousService;
import com.bigfive.keneya.util.PaginationHelper;
import com.bigfive.keneya.util.SessionManager;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class MedecinPlanningController {

    @FXML private Button tabTous;
    @FXML private Button tabConfirmes;
    @FXML private Button tabTermines;
    @FXML private Button tabAnnules;
    @FXML private TextField searchField;
    @FXML private Label feedbackLabel;

    @FXML private TableView<RdvPlanningItem> rdvTable;
    @FXML private TableColumn<RdvPlanningItem, String> colDateHeure;
    @FXML private TableColumn<RdvPlanningItem, String> colPatient;
    @FXML private TableColumn<RdvPlanningItem, String> colType;
    @FXML private TableColumn<RdvPlanningItem, String> colMotif;
    @FXML private TableColumn<RdvPlanningItem, String> colStatut;
    @FXML private TableColumn<RdvPlanningItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final RendezVousService rendezVousService = new RendezVousService();
    private final ObservableList<RdvPlanningItem> tousLesRdv = FXCollections.observableArrayList();
    private String filtreStatut = "TOUS";

    @FXML
    public void initialize() {
        colDateHeure.setCellValueFactory(d -> d.getValue().dateHeureProperty());
        colPatient.setCellValueFactory(d -> d.getValue().patientProperty());
        colType.setCellValueFactory(d -> d.getValue().typeProperty());
        colMotif.setCellValueFactory(d -> d.getValue().motifProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colPatient.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) { setText(null); return; }
                setText(p);
                setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
            }
        });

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
            private final Button btnTerminer = new Button("Clôturer");
            private final Button btnAnnuler = new Button("Annuler");

            {
                btnTerminer.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #15803D; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 9px; -fx-cursor: hand;");
                btnAnnuler.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 9px; -fx-cursor: hand;");

                btnTerminer.setOnAction(e -> {
                    RdvPlanningItem r = getTableView().getItems().get(getIndex());
                    try {
                        if (r.getIdRdv() > 0) {
                            rendezVousService.cloturerRendezVous(r.getIdRdv(), "Consultation clôturée", r.getMotif());
                        }
                        chargerPlanning();
                        feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                        feedbackLabel.setText("✓ Rendez-vous de " + r.getPatient() + " clôturé (facture générée)");
                        appliquerFiltres();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                        feedbackLabel.setText("Erreur clôture : " + ex.getMessage());
                    }
                });

                btnAnnuler.setOnAction(e -> {
                    RdvPlanningItem r = getTableView().getItems().get(getIndex());
                    try {
                        if (r.getIdRdv() > 0) {
                            rendezVousService.annulerRendezVous(r.getIdRdv());
                        }
                        chargerPlanning();
                        feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                        feedbackLabel.setText("✓ Rendez-vous de " + r.getPatient() + " annulé");
                        appliquerFiltres();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                        feedbackLabel.setText("Erreur annulation : " + ex.getMessage());
                    }
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    RdvPlanningItem r = getTableView().getItems().get(getIndex());
                    boolean confirme = "Confirmé".equalsIgnoreCase(r.getStatut());
                    if (!confirme) {
                        setGraphic(null);
                    } else {
                        HBox box = new HBox(6.0, btnTerminer, btnAnnuler);
                        box.setAlignment(Pos.CENTER_LEFT);
                        setGraphic(box);
                    }
                }
            }
        });

        chargerPlanning();

        if (searchField != null) {
            searchField.textProperty().addListener((obs, o, n) -> appliquerFiltres());
        }
        appliquerFiltres();
    }

    private void chargerPlanning() {
        try {
            if (SessionManager.getIdMedecin() > 0) {
                tousLesRdv.setAll(rendezVousService.listerPlanningMedecin(SessionManager.getIdMedecin()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            tousLesRdv.clear();
            if (feedbackLabel != null) {
                feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedbackLabel.setText("Erreur chargement planning : " + e.getMessage());
            }
        }
    }

    @FXML private void filtrerTous() { filtreStatut = "TOUS"; activerOnglet(tabTous); appliquerFiltres(); }
    @FXML private void filtrerConfirmes() { filtreStatut = "Confirmé"; activerOnglet(tabConfirmes); appliquerFiltres(); }
    @FXML private void filtrerTermines() { filtreStatut = "Terminé"; activerOnglet(tabTermines); appliquerFiltres(); }
    @FXML private void filtrerAnnules() { filtreStatut = "Annulé"; activerOnglet(tabAnnules); appliquerFiltres(); }

    private void activerOnglet(Button actif) {
        for (Button b : List.of(tabTous, tabConfirmes, tabTermines, tabAnnules)) {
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
        String q = (searchField != null) ? normaliser(searchField.getText()) : "";
        List<RdvPlanningItem> filtres = tousLesRdv.stream()
                .filter(r -> "TOUS".equals(filtreStatut) || normaliser(r.getStatut()).equals(normaliser(filtreStatut)))
                .filter(r -> q.isEmpty()
                        || normaliser(r.getPatient()).contains(q)
                        || normaliser(r.getMotif()).contains(q)
                        || normaliser(r.getType()).contains(q)
                        || normaliser(r.getDateHeure()).contains(q)
                        || normaliser(r.getStatut()).contains(q))
                .collect(Collectors.toList());

        PaginationHelper.paginer(rdvTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    @FXML
    private void handlePlanifierRdv() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (rdvTable.getScene() != null) modal.initOwner(rdvTable.getScene().getWindow());
        modal.setTitle("KENEYA — Planifier un rendez-vous");

        VBox box = new VBox(12.0);
        box.setPrefWidth(430.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Nouveau créneau de rendez-vous");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        ComboBox<PatientChoix> cbPatient = new ComboBox<>();
        try {
            cbPatient.setItems(FXCollections.observableArrayList(rendezVousService.listerPatientsDisponibles()));
            if (!cbPatient.getItems().isEmpty()) {
                cbPatient.setValue(cbPatient.getItems().get(0));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        cbPatient.setMaxWidth(Double.MAX_VALUE);
        cbPatient.setPrefHeight(36.0);

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("Consultation", "Suivi", "Vaccination", "Bilan"));
        cbType.setValue("Consultation");
        cbType.setMaxWidth(Double.MAX_VALUE);
        cbType.setPrefHeight(36.0);

        DatePicker dpDate = new DatePicker(LocalDate.now());
        dpDate.setMaxWidth(Double.MAX_VALUE);
        dpDate.setPrefHeight(36.0);

        ComboBox<String> cbHeure = new ComboBox<>(FXCollections.observableArrayList("09h00", "10h30", "11h30", "14h30", "16h00"));
        cbHeure.setValue("10h30");
        cbHeure.setMaxWidth(Double.MAX_VALUE);
        cbHeure.setPrefHeight(36.0);

        TextField tfMotif = new TextField();
        tfMotif.setPromptText("Motif du rendez-vous");
        tfMotif.setPrefHeight(36.0);
        tfMotif.getStyleClass().add("champ-texte");

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button("Ajouter au planning");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            PatientChoix patientChoisi = cbPatient.getValue();
            if (patientChoisi == null) return;
            LocalDate dateChoisie = dpDate.getValue() != null ? dpDate.getValue() : LocalDate.now();
            String[] hm = cbHeure.getValue().split("h");
            LocalTime heure = LocalTime.of(Integer.parseInt(hm[0]), Integer.parseInt(hm[1]));
            String motif = tfMotif.getText().trim().isEmpty() ? cbType.getValue() + " programmée" : tfMotif.getText().trim();
            try {
                rendezVousService.planifierRendezVousMedecin(SessionManager.getIdMedecin(), patientChoisi.idMembre(), dateChoisie, heure, motif);
                chargerPlanning();
                feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedbackLabel.setText("✓ Rendez-vous planifié pour " + patientChoisi.nomComplet());
                appliquerFiltres();
                modal.close();
            } catch (Exception ex) {
                ex.printStackTrace();
                feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedbackLabel.setText("Erreur planification : " + ex.getMessage());
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Patient"), cbPatient,
                new Label("Type de visite"), cbType,
                new Label("Date"), dpDate,
                new Label("Heure"), cbHeure,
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

    public static class RdvPlanningItem {
        private final int idRdv;
        private final SimpleStringProperty dateHeure, patient, type, motif, statut;

        public RdvPlanningItem(String dateHeure, String patient, String type, String motif, String statut) {
            this(0, dateHeure, patient, type, motif, statut);
        }

        public RdvPlanningItem(int idRdv, String dateHeure, String patient, String type, String motif, String statut) {
            this.idRdv = idRdv;
            this.dateHeure = new SimpleStringProperty(dateHeure);
            this.patient = new SimpleStringProperty(patient);
            this.type = new SimpleStringProperty(type);
            this.motif = new SimpleStringProperty(motif);
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdRdv() { return idRdv; }

        public String getDateHeure() { return dateHeure.get(); }
        public String getPatient() { return patient.get(); }
        public String getType() { return type.get(); }
        public String getMotif() { return motif.get(); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { this.statut.set(s); }

        public SimpleStringProperty dateHeureProperty() { return dateHeure; }
        public SimpleStringProperty patientProperty() { return patient; }
        public SimpleStringProperty typeProperty() { return type; }
        public SimpleStringProperty motifProperty() { return motif; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}