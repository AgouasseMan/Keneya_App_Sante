package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.DashboardStats;
import com.bigfive.keneya.service.FactureService;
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

public class PatientDashboardController {

    private final PatientDAO patientDAO = new PatientDAO();
    private final RendezVousService rendezVousService = new RendezVousService();

    @FXML private Label kpiRdvValeur;
    @FXML private Label kpiRdvDetail;
    @FXML private Label kpiVaccinValeur;
    @FXML private Label kpiVaccinDetail;
    @FXML private Label kpiFactureValeur;
    @FXML private Label kpiFactureDetail;

    @FXML private TableView<RendezVousItem> rdvTable;
    @FXML private TableColumn<RendezVousItem, String> colPatient;
    @FXML private TableColumn<RendezVousItem, String> colMedecin;
    @FXML private TableColumn<RendezVousItem, String> colSpecialite;
    @FXML private TableColumn<RendezVousItem, String> colDate;
    @FXML private TableColumn<RendezVousItem, String> colHeure;
    @FXML private TableColumn<RendezVousItem, String> colClinique;
    @FXML private TableColumn<RendezVousItem, String> colStatut;
    @FXML private TableColumn<RendezVousItem, String> colActions;
    @FXML private Label paginationInfoLabel;

    @FXML
    public void initialize() {
        colPatient.setCellValueFactory(data -> data.getValue().patientProperty());
        colMedecin.setCellValueFactory(data -> data.getValue().medecinProperty());
        colSpecialite.setCellValueFactory(data -> data.getValue().specialiteProperty());
        colDate.setCellValueFactory(data -> data.getValue().dateProperty());
        colHeure.setCellValueFactory(data -> data.getValue().heureProperty());
        colClinique.setCellValueFactory(data -> data.getValue().cliniqueProperty());
        colStatut.setCellValueFactory(data -> data.getValue().statutProperty());

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(statut);
                if ("Confirmé".equalsIgnoreCase(statut)) {
                    badge.getStyleClass().add("badge-valide");
                } else if ("Annulé".equalsIgnoreCase(statut)) {
                    badge.getStyleClass().add("badge-refuse");
                } else {
                    badge.getStyleClass().add("badge-attente");
                }
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnConsulter = new Button("Consulter");

            {
                btnConsulter.getStyleClass().add("bouton-secondaire");
                btnConsulter.setStyle("-fx-padding: 4px 10px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnConsulter.setOnAction(event -> {
                    RendezVousItem item = getTableView().getItems().get(getIndex());
                    afficherDetailsRendezVous(item);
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

        chargerDonneesInitiales();
    }

    private void chargerDonneesInitiales() {
        ObservableList<RendezVousItem> liste = FXCollections.observableArrayList();
        try {
            int idFamille = SessionManager.getIdFamille();
            if (idFamille > 0) {
                DashboardStats stats = patientDAO.chargerDashboardStats(idFamille);
                kpiRdvValeur.setText(stats.rdvAvenir() + (stats.rdvAvenir() > 1 ? " rendez-vous" : " rendez-vous"));
                kpiRdvDetail.setText(stats.prochainRdvDetail());
                kpiVaccinValeur.setText(stats.totalVaccins() + (stats.totalVaccins() > 1 ? " vaccins" : " vaccin"));
                kpiVaccinDetail.setText(stats.rappelsVaccins() > 0
                        ? stats.rappelsVaccins() + " rappel(s) prévu(s)"
                        : "Carnet à jour");
                kpiFactureValeur.setText(FactureService.formaterFCFA(stats.montantFacturesAPayer()));
                kpiFactureDetail.setText(stats.nbFacturesAPayer() + " facture(s) à payer");

                liste.addAll(rendezVousService.listerRdvDashboardPatient(idFamille));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        rdvTable.setItems(liste);
        paginationInfoLabel.setText(liste.isEmpty()
                ? "Aucun rendez-vous enregistré"
                : "Affichage de 1 à " + liste.size() + " sur " + liste.size() + " éléments");
    }

    private void afficherDetailsRendezVous(RendezVousItem rdv) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("KENEYA — Détails du rendez-vous");
        alert.setHeaderText("Consultation de " + rdv.getPatient());
        alert.setContentText(
                "Médecin : " + rdv.getMedecin() + " (" + rdv.getSpecialite() + ")\n" +
                        "Clinique : " + rdv.getClinique() + "\n" +
                        "Date et heure : " + rdv.getDate() + " à " + rdv.getHeure() + "\n" +
                        "Statut : " + rdv.getStatut()
        );
        alert.showAndWait();
    }

    @FXML
    private void handleNouveauRendezVous() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/patient_rendezvous.fxml", "Rendez-vous", 1);
        }
    }

    @FXML
    private void ouvrirMaFamille(MouseEvent event) {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/patient_famille.fxml", "Ma Famille", 2);
        }
    }

    @FXML
    private void ouvrirVaccinations(MouseEvent event) {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/patient_vaccinations.fxml", "Carnets de vaccination", 4);
        }
    }

    @FXML
    private void ouvrirDocuments(MouseEvent event) {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/patient_documents.fxml", "Mes Documents", 5);
        }
    }

    public static class RendezVousItem {
        private final SimpleStringProperty patient;
        private final SimpleStringProperty medecin;
        private final SimpleStringProperty specialite;
        private final SimpleStringProperty date;
        private final SimpleStringProperty heure;
        private final SimpleStringProperty clinique;
        private final SimpleStringProperty statut;

        public RendezVousItem(String patient, String medecin, String specialite,
                              String date, String heure, String clinique, String statut) {
            this.patient = new SimpleStringProperty(patient);
            this.medecin = new SimpleStringProperty(medecin);
            this.specialite = new SimpleStringProperty(specialite);
            this.date = new SimpleStringProperty(date);
            this.heure = new SimpleStringProperty(heure);
            this.clinique = new SimpleStringProperty(clinique);
            this.statut = new SimpleStringProperty(statut);
        }

        public String getPatient() { return patient.get(); }
        public SimpleStringProperty patientProperty() { return patient; }

        public String getMedecin() { return medecin.get(); }
        public SimpleStringProperty medecinProperty() { return medecin; }

        public String getSpecialite() { return specialite.get(); }
        public SimpleStringProperty specialiteProperty() { return specialite; }

        public String getDate() { return date.get(); }
        public SimpleStringProperty dateProperty() { return date; }

        public String getHeure() { return heure.get(); }
        public SimpleStringProperty heureProperty() { return heure; }

        public String getClinique() { return clinique.get(); }
        public SimpleStringProperty cliniqueProperty() { return clinique; }

        public String getStatut() { return statut.get(); }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}