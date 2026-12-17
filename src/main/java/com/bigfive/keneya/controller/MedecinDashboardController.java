package com.bigfive.keneya.controller;

import com.bigfive.keneya.service.RendezVousService;
import com.bigfive.keneya.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;

public class MedecinDashboardController {

    private final RendezVousService rendezVousService = new RendezVousService();

    @FXML private TableView<ConsultationJourItem> consultationsTable;
    @FXML private TableColumn<ConsultationJourItem, String> colHeure;
    @FXML private TableColumn<ConsultationJourItem, String> colPatient;
    @FXML private TableColumn<ConsultationJourItem, String> colAge;
    @FXML private TableColumn<ConsultationJourItem, String> colMotif;
    @FXML private TableColumn<ConsultationJourItem, String> colClinique;
    @FXML private TableColumn<ConsultationJourItem, String> colStatut;
    @FXML private TableColumn<ConsultationJourItem, String> colActions;
    @FXML private Label paginationInfoLabel;

    @FXML
    public void initialize() {
        colHeure.setCellValueFactory(d -> d.getValue().heureProperty());
        colPatient.setCellValueFactory(d -> d.getValue().patientProperty());
        colAge.setCellValueFactory(d -> d.getValue().ageProperty());
        colMotif.setCellValueFactory(d -> d.getValue().motifProperty());
        colClinique.setCellValueFactory(d -> d.getValue().cliniqueProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(statut);
                badge.getStyleClass().add("Confirmé".equalsIgnoreCase(statut) ? "badge-valide" : "badge-attente");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnConsulter = new Button("Consulter");

            {
                btnConsulter.getStyleClass().add("bouton-secondaire");
                btnConsulter.setStyle("-fx-padding: 4px 10px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnConsulter.setOnAction(e -> {
                    if (MainLayoutController.getInstance() != null) {
                        MainLayoutController.getInstance().chargerVue("/fxml/medecin_consultations.fxml", "Mes Consultations", 2);
                    }
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    HBox box = new HBox(btnConsulter);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                }
            }
        });

        ObservableList<ConsultationJourItem> liste = FXCollections.observableArrayList();
        try {
            if (SessionManager.getIdMedecin() > 0) {
                liste.addAll(rendezVousService.listerConsultationsDashboardMedecin(SessionManager.getIdMedecin()));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        consultationsTable.setItems(liste);
        double h = 40.0 + (Math.max(1, liste.size()) * 46.0);
        consultationsTable.setPrefHeight(h);
        consultationsTable.setMinHeight(h);
        consultationsTable.setMaxHeight(h);
        paginationInfoLabel.setText(liste.isEmpty()
                ? "Aucun rendez-vous programmé"
                : "Affichage de 1 à " + liste.size() + " sur " + liste.size() + " éléments");
    }

    @FXML
    private void handleVoirPlanning() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/medecin_planning.fxml", "Mon Planning", 1);
        }
    }

    @FXML
    private void ouvrirConsultations(MouseEvent event) {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/medecin_consultations.fxml", "Mes Consultations", 2);
        }
    }

    @FXML
    private void ouvrirOrdonnances(MouseEvent event) {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/medecin_ordonnances.fxml", "Ordonnances", 4);
        }
    }

    @FXML
    private void ouvrirPatients(MouseEvent event) {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/medecin_patients.fxml", "Patients", 3);
        }
    }

    public static class ConsultationJourItem {
        private final SimpleStringProperty heure, patient, age, motif, clinique, statut;

        public ConsultationJourItem(String heure, String patient, String age, String motif, String clinique, String statut) {
            this.heure = new SimpleStringProperty(heure);
            this.patient = new SimpleStringProperty(patient);
            this.age = new SimpleStringProperty(age);
            this.motif = new SimpleStringProperty(motif);
            this.clinique = new SimpleStringProperty(clinique);
            this.statut = new SimpleStringProperty(statut);
        }

        public SimpleStringProperty heureProperty() { return heure; }
        public SimpleStringProperty patientProperty() { return patient; }
        public SimpleStringProperty ageProperty() { return age; }
        public SimpleStringProperty motifProperty() { return motif; }
        public SimpleStringProperty cliniqueProperty() { return clinique; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}