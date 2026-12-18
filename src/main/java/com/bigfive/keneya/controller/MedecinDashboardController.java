package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.MedecinDAO;
import com.bigfive.keneya.dao.MedecinDAO.MedecinDashboardStats;
import com.bigfive.keneya.util.PaginationHelper;
import com.bigfive.keneya.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;

import java.util.List;

public class MedecinDashboardController {

    private final MedecinDAO medecinDAO = new MedecinDAO();

    @FXML private Label kpiRdvJourBadge;
    @FXML private Label kpiRdvJourValeur;
    @FXML private Label kpiRdvJourDetail;
    @FXML private Label kpiConfirmesBadge;
    @FXML private Label kpiConfirmesValeur;
    @FXML private Label kpiConfirmesDetail;
    @FXML private Label kpiPatientsBadge;
    @FXML private Label kpiPatientsValeur;
    @FXML private Label kpiPatientsDetail;
    @FXML private Label carteConsultDetail;

    @FXML private TableView<ConsultationJourItem> consultationsTable;
    @FXML private TableColumn<ConsultationJourItem, String> colHeure;
    @FXML private TableColumn<ConsultationJourItem, String> colPatient;
    @FXML private TableColumn<ConsultationJourItem, String> colAge;
    @FXML private TableColumn<ConsultationJourItem, String> colMotif;
    @FXML private TableColumn<ConsultationJourItem, String> colClinique;
    @FXML private TableColumn<ConsultationJourItem, String> colStatut;
    @FXML private TableColumn<ConsultationJourItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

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

        List<ConsultationJourItem> liste = List.of();
        try {
            int idMed = SessionManager.getIdMedecin();
            if (idMed > 0) {
                MedecinDashboardStats stats = medecinDAO.chargerDashboardStats(idMed);
                kpiRdvJourValeur.setText(stats.rdvAujourdhui() + (stats.rdvAujourdhui() > 1 ? " patients" : " patient"));
                kpiRdvJourDetail.setText(stats.clinique() + " · Aujourd'hui");
                kpiRdvJourBadge.setText(stats.rdvAujourdhui() > 0 ? "Actif" : "Aucun");
                kpiRdvJourBadge.getStyleClass().setAll(stats.rdvAujourdhui() > 0 ? "badge-valide" : "badge-attente");

                kpiConfirmesValeur.setText(stats.rdvConfirmes() + (stats.rdvConfirmes() > 1 ? " patients" : " patient"));
                kpiConfirmesDetail.setText(stats.prochainPatient());
                kpiConfirmesBadge.setText(stats.rdvConfirmes() > 0 ? "À venir" : "Libre");
                kpiConfirmesBadge.getStyleClass().setAll(stats.rdvConfirmes() > 0 ? "badge-attente" : "badge-valide");

                kpiPatientsValeur.setText(stats.nbPatientsSuivis() + (stats.nbPatientsSuivis() > 1 ? " dossiers" : " dossier"));
                kpiPatientsDetail.setText(stats.consultationsTerminees() + (stats.consultationsTerminees() > 1 ? " consultations terminées" : " consultation terminée"));
                kpiPatientsBadge.setText("Base active");

                carteConsultDetail.setText(stats.consultationsTerminees() + (stats.consultationsTerminees() > 1 ? " consultations terminées" : " consultation terminée"));

                liste = medecinDAO.listerConsultationsDashboard(idMed);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        PaginationHelper.paginer(consultationsTable, liste, paginationInfoLabel, paginationButtonsBox, 6, 1);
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