package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.DashboardStats;
import com.bigfive.keneya.util.PaginationHelper;
import com.bigfive.keneya.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Locale;

public class PatientDashboardController {

    private final PatientDAO patientDAO = new PatientDAO();

    @FXML private Label kpiRdvBadge;
    @FXML private Label kpiRdvValeur;
    @FXML private Label kpiRdvDetail;
    @FXML private Label kpiVaccinBadge;
    @FXML private Label kpiVaccinValeur;
    @FXML private Label kpiVaccinDetail;
    @FXML private Label kpiFactureBadge;
    @FXML private Label kpiFactureValeur;
    @FXML private Label kpiFactureDetail;

    @FXML private Label carteFamilleDetail;
    @FXML private Label carteVaccinDetail;
    @FXML private Label carteDocumentsDetail;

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
    @FXML private HBox paginationButtonsBox;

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
        List<RendezVousItem> liste = List.of();
        try {
            int idFamille = SessionManager.getIdFamille();
            int idMembre = SessionManager.getIdMembre();
            if (SessionManager.estPatientActif()) {
                DashboardStats stats = patientDAO.chargerDashboardStats(idFamille, idMembre);
                kpiRdvValeur.setText(stats.rdvAvenir() + " rendez-vous");
                kpiRdvDetail.setText(stats.prochainRdvDetail());
                kpiRdvBadge.setText(stats.rdvAvenir() > 0 ? "Confirmé" : "Aucun");
                kpiRdvBadge.getStyleClass().setAll(stats.rdvAvenir() > 0 ? "badge-valide" : "badge-attente");

                kpiVaccinValeur.setText(stats.totalVaccins() + (stats.totalVaccins() > 1 ? " vaccins" : " vaccin"));
                kpiVaccinDetail.setText(stats.rappelsVaccins() > 0
                        ? stats.prochainVaccinDetail()
                        : "Carnet à jour");
                kpiVaccinBadge.setText(stats.rappelsVaccins() > 0 ? stats.rappelsVaccins() + " rappel(s)" : "À jour");
                kpiVaccinBadge.getStyleClass().setAll(stats.rappelsVaccins() > 0 ? "badge-attente" : "badge-valide");

                kpiFactureValeur.setText(String.format(Locale.FRANCE, "%,d FCFA", stats.montantFacturesAPayer())
                        .replace('\u00A0', ' ').replace('\u202F', ' '));
                kpiFactureDetail.setText(stats.nbFacturesAPayer() + (stats.nbFacturesAPayer() > 1 ? " factures à payer" : " facture à payer"));
                kpiFactureBadge.setText(stats.nbFacturesAPayer() > 0 ? "À payer" : "Soldé");
                kpiFactureBadge.getStyleClass().setAll(stats.nbFacturesAPayer() > 0 ? "badge-refuse" : "badge-valide");

                String texteFamille = idFamille > 0
                        ? stats.nbMembresFamille() + (stats.nbMembresFamille() > 1 ? " membres enregistrés" : " membre enregistré")
                        : "Suivi individuel";
                if (stats.medecinReferent() != null && !stats.medecinReferent().isBlank()) {
                    texteFamille += " · " + stats.medecinReferent();
                }
                carteFamilleDetail.setText(texteFamille);
                carteVaccinDetail.setText(stats.rappelsVaccins() + (stats.rappelsVaccins() > 1 ? " rappels à venir" : " rappel à venir"));
                carteDocumentsDetail.setText(stats.nbDocuments() + (stats.nbDocuments() > 1 ? " documents archivés" : " document archivé"));

                liste = patientDAO.listerRdvDashboard(idFamille, idMembre);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        PaginationHelper.paginer(rdvTable, liste, paginationInfoLabel, paginationButtonsBox, 6, 1);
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