package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.MedecinDAO;
import com.bigfive.keneya.dao.MedecinDAO.PatientChoix;
import com.bigfive.keneya.dao.MedecinDAO.ProfilMedecin;
import com.bigfive.keneya.util.PaginationHelper;
import com.bigfive.keneya.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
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

public class MedecinConsultationsController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> patientFilterCombo;
    @FXML private Label feedbackLabel;

    @FXML private TableView<ConsultationItem> consultationsTable;
    @FXML private TableColumn<ConsultationItem, String> colDate;
    @FXML private TableColumn<ConsultationItem, String> colPatient;
    @FXML private TableColumn<ConsultationItem, String> colDiagnostic;
    @FXML private TableColumn<ConsultationItem, String> colPrescription;
    @FXML private TableColumn<ConsultationItem, String> colControle;
    @FXML private TableColumn<ConsultationItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final MedecinDAO medecinDAO = new MedecinDAO();
    private final ObservableList<ConsultationItem> toutesLesConsultations = FXCollections.observableArrayList();
    private List<PatientChoix> membresDisponibles = List.of();

    @FXML
    public void initialize() {
        try {
            membresDisponibles = medecinDAO.listerTousLesMembresPourCombo();
        } catch (Exception e) {
            e.printStackTrace();
            membresDisponibles = List.of();
        }

        ObservableList<String> nomsPatients = FXCollections.observableArrayList("Tous les patients");
        membresDisponibles.forEach(m -> nomsPatients.add(m.nomComplet()));
        patientFilterCombo.setItems(nomsPatients);
        patientFilterCombo.setValue("Tous les patients");

        colDate.setCellValueFactory(d -> d.getValue().dateProperty());
        colPatient.setCellValueFactory(d -> d.getValue().patientProperty());
        colDiagnostic.setCellValueFactory(d -> d.getValue().diagnosticProperty());
        colPrescription.setCellValueFactory(d -> d.getValue().prescriptionProperty());
        colControle.setCellValueFactory(d -> d.getValue().controleProperty());

        colPatient.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) { setText(null); return; }
                setText(p);
                setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnOrdonnance = new Button("Ordonnance");

            {
                btnOrdonnance.getStyleClass().add("bouton-secondaire");
                btnOrdonnance.setStyle("-fx-padding: 4px 10px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnOrdonnance.setOnAction(e -> ouvrirApercuOrdonnance(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnOrdonnance);
            }
        });

        chargerConsultations();

        if (searchField != null) {
            searchField.textProperty().addListener((obs, o, n) -> appliquerFiltres());
        }
        patientFilterCombo.setOnAction(e -> appliquerFiltres());

        appliquerFiltres();
    }

    private void chargerConsultations() {
        try {
            if (SessionManager.getIdMedecin() > 0) {
                toutesLesConsultations.setAll(medecinDAO.listerConsultations(SessionManager.getIdMedecin()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            toutesLesConsultations.clear();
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
        String patient = patientFilterCombo.getValue();

        List<ConsultationItem> filtres = toutesLesConsultations.stream()
                .filter(c -> q.isEmpty()
                        || normaliser(c.getPatient()).contains(q)
                        || normaliser(c.getDiagnostic()).contains(q)
                        || normaliser(c.getPrescription()).contains(q)
                        || normaliser(c.getDate()).contains(q)
                        || normaliser(c.getControle()).contains(q)
                        || normaliser(c.constantes).contains(q))
                .filter(c -> patient == null
                        || "Tous les patients".equals(patient)
                        || normaliser(c.getPatient()).equals(normaliser(patient)))
                .collect(Collectors.toList());

        PaginationHelper.paginer(consultationsTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    @FXML
    private void handleNouvelleConsultation() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (consultationsTable.getScene() != null) modal.initOwner(consultationsTable.getScene().getWindow());
        modal.setTitle("KENEYA — Nouvelle consultation & ordonnance");

        VBox box = new VBox(12.0);
        box.setPrefWidth(460.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Enregistrer un compte-rendu médical");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        ComboBox<PatientChoix> cbPatient = new ComboBox<>(FXCollections.observableArrayList(membresDisponibles));
        if (!membresDisponibles.isEmpty()) {
            cbPatient.setValue(membresDisponibles.get(0));
        }
        cbPatient.setMaxWidth(Double.MAX_VALUE);
        cbPatient.setPrefHeight(36.0);

        TextField tfDiag = creerChamp("Ex : Angine virale, contrôle croissance...");
        TextField tfConstantes = creerChamp("Ex : Poids 22 kg · T° 37,5 °C · TA 11/7");
        TextArea taOrdonnance = new TextArea();
        taOrdonnance.setPromptText("Détail de la prescription et posologie...");
        taOrdonnance.setPrefRowCount(3);
        taOrdonnance.setWrapText(true);

        TextField tfControle = creerChamp("Ex : 30/12/2026 ou Aucun");

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button("Valider et générer l'ordonnance");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            String diag = tfDiag.getText().trim();
            PatientChoix patientChoisi = cbPatient.getValue();
            if (!diag.isEmpty() && patientChoisi != null) {
                String rx = taOrdonnance.getText().trim().isEmpty() ? "Conseils hygiéno-diététiques" : taOrdonnance.getText().trim();
                String ctrl = tfControle.getText().trim().isEmpty() ? "—" : tfControle.getText().trim();
                String cst = tfConstantes.getText().trim().isEmpty() ? "Constantes normales" : tfConstantes.getText().trim();
                try {
                    medecinDAO.enregistrerConsultation(SessionManager.getIdMedecin(), patientChoisi.idMembre(), diag, rx, cst, ctrl);
                    chargerConsultations();
                    feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                    feedbackLabel.setText("✓ Consultation et ordonnance enregistrées pour " + patientChoisi.nomComplet());
                    appliquerFiltres();
                    modal.close();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                    feedbackLabel.setText("Erreur enregistrement : " + ex.getMessage());
                }
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Patient"), cbPatient,
                new Label("Diagnostic"), tfDiag,
                new Label("Constantes & examen clinique"), tfConstantes,
                new Label("Ordonnance"), taOrdonnance,
                new Label("Prochain rendez-vous de contrôle"), tfControle,
                actions
        );

        afficherModal(modal, box);
    }

    private void ouvrirApercuOrdonnance(ConsultationItem c) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (consultationsTable.getScene() != null) modal.initOwner(consultationsTable.getScene().getWindow());
        modal.setTitle("KENEYA — Ordonnance : " + c.getPatient());

        VBox root = new VBox(16.0);
        root.setPadding(new Insets(20.0));
        root.setStyle("-fx-background-color: #F1F5F9;");

        VBox feuille = new VBox(14.0);
        feuille.setPrefWidth(500.0);
        feuille.setPadding(new Insets(24.0));
        feuille.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 10px; -fx-background-radius: 10px;");

        HBox head = new HBox();
        VBox med = new VBox(2.0);
        String nomMedecin = SessionManager.getNomComplet() != null ? SessionManager.getNomComplet() : "Médecin KENEYA";
        String specClin = "KENEYA";
        try {
            ProfilMedecin pm = medecinDAO.chargerProfilMedecin(SessionManager.getIdMedecin());
            if (pm != null) {
                nomMedecin = pm.nomComplet();
                specClin = pm.specialite() + " · " + pm.clinique();
            }
        } catch (Exception ignored) {}
        Label lDoc = new Label(nomMedecin);
        lDoc.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;");
        Label lSpec = new Label(specClin);
        lSpec.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        med.getChildren().addAll(lDoc, lSpec);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label lDate = new Label("Abidjan, le " + c.getDate());
        lDate.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        head.getChildren().addAll(med, sp, lDate);

        Label lPat = new Label("Patient : " + c.getPatient() + "   |   Diagnostic : " + c.getDiagnostic());
        lPat.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        VBox rxBox = new VBox(8.0);
        rxBox.setPadding(new Insets(14.0));
        rxBox.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        Label rxTit = new Label("PRESCRIPTION MÉDICALE");
        rxTit.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        Label rxBody = new Label(c.getPrescription());
        rxBody.setWrapText(true);
        rxBody.setStyle("-fx-font-size: 13px; -fx-text-fill: #1E293B;");
        Label rxObs = new Label("Examen : " + c.constantes + " · Prochain suivi : " + c.getControle());
        rxObs.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        rxBox.getChildren().addAll(rxTit, rxBody, rxObs);

        feuille.getChildren().addAll(head, lPat, rxBox);

        HBox footer = new HBox(10.0);
        footer.setAlignment(Pos.CENTER_RIGHT);

        Button btnImprimer = new Button("Imprimer");
        btnImprimer.getStyleClass().add("bouton-secondaire");
        btnImprimer.setOnAction(e -> {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job != null && job.showPrintDialog(modal)) {
                if (job.printPage(feuille)) job.endJob();
            }
        });

        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-primaire");
        btnFermer.setOnAction(e -> modal.close());

        footer.getChildren().addAll(btnImprimer, btnFermer);
        root.getChildren().addAll(feuille, footer);

        afficherModal(modal, root);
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

    public static class ConsultationItem {
        private final SimpleStringProperty date, patient, diagnostic, prescription, controle;
        final String constantes;

        public ConsultationItem(String date, String patient, String diagnostic, String prescription, String controle, String constantes) {
            this.date = new SimpleStringProperty(date);
            this.patient = new SimpleStringProperty(patient);
            this.diagnostic = new SimpleStringProperty(diagnostic);
            this.prescription = new SimpleStringProperty(prescription);
            this.controle = new SimpleStringProperty(controle);
            this.constantes = constantes;
        }

        public String getDate() { return date.get(); }
        public String getPatient() { return patient.get(); }
        public String getDiagnostic() { return diagnostic.get(); }
        public String getPrescription() { return prescription.get(); }
        public String getControle() { return controle.get(); }

        public SimpleStringProperty dateProperty() { return date; }
        public SimpleStringProperty patientProperty() { return patient; }
        public SimpleStringProperty diagnosticProperty() { return diagnostic; }
        public SimpleStringProperty prescriptionProperty() { return prescription; }
        public SimpleStringProperty controleProperty() { return controle; }
    }
}