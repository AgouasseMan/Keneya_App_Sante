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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class MedecinFacturationController {

    @FXML private Label kpiAttenteMontantLabel;
    @FXML private Label kpiAttenteDetailLabel;
    @FXML private Label kpiPayeMontantLabel;
    @FXML private Label kpiPayeDetailLabel;

    @FXML private ComboBox<String> patientCombo;
    @FXML private ComboBox<String> prestationCombo;
    @FXML private TextField quantiteField;
    @FXML private TextField prixField;
    @FXML private ComboBox<String> statutFilterCombo;

    @FXML private TableView<FactureMedecinItem> facturesTable;
    @FXML private TableColumn<FactureMedecinItem, String> colNumero;
    @FXML private TableColumn<FactureMedecinItem, String> colDate;
    @FXML private TableColumn<FactureMedecinItem, String> colPatient;
    @FXML private TableColumn<FactureMedecinItem, String> colPrestation;
    @FXML private TableColumn<FactureMedecinItem, String> colMontant;
    @FXML private TableColumn<FactureMedecinItem, String> colStatut;
    @FXML private TableColumn<FactureMedecinItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final MedecinDAO medecinDAO = new MedecinDAO();
    private final ObservableList<FactureMedecinItem> toutesLesFactures = FXCollections.observableArrayList();
    private final Map<String, Integer> membresIds = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        try {
            for (PatientChoix p : medecinDAO.listerTousLesMembresPourCombo()) {
                membresIds.put(p.nomComplet(), p.idMembre());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        patientCombo.setItems(FXCollections.observableArrayList(membresIds.keySet()));
        if (!patientCombo.getItems().isEmpty()) {
            patientCombo.setValue(patientCombo.getItems().get(0));
        }

        prestationCombo.setItems(FXCollections.observableArrayList(
                "Consultation de pédiatrie",
                "Consultation de suivi",
                "Vaccination & rappel",
                "Bilan pédiatrique complet"
        ));
        prestationCombo.setValue("Consultation de pédiatrie");
        prestationCombo.setOnAction(e -> {
            String p = prestationCombo.getValue();
            if ("Vaccination & rappel".equals(p)) prixField.setText("20000");
            else if ("Bilan pédiatrique complet".equals(p)) prixField.setText("25000");
            else prixField.setText("15000");
        });

        statutFilterCombo.setItems(FXCollections.observableArrayList("Tous les statuts", "À payer", "Payée"));
        statutFilterCombo.setValue("Tous les statuts");
        statutFilterCombo.setOnAction(e -> appliquerFiltre());

        colNumero.setCellValueFactory(d -> d.getValue().numeroProperty());
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());
        colPatient.setCellValueFactory(d -> d.getValue().patientProperty());
        colPrestation.setCellValueFactory(d -> d.getValue().prestationProperty());
        colMontant.setCellValueFactory(d -> d.getValue().montantTexteProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colNumero.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String num, boolean empty) {
                super.updateItem(num, empty);
                if (empty || num == null) {
                    setText(null);
                    return;
                }
                setText(num);
                setStyle("-fx-text-fill: #2563EB; -fx-font-weight: bold;");
            }
        });

        colMontant.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null) {
                    setText(null);
                    return;
                }
                setText(m);
                setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
            }
        });

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(statut);
                badge.getStyleClass().add("Payée".equalsIgnoreCase(statut) ? "badge-valide" : "badge-refuse");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnConsulter = new Button("Consulter");

            {
                btnConsulter.getStyleClass().add("bouton-secondaire");
                btnConsulter.setStyle("-fx-padding: 4px 12px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnConsulter.setOnAction(e -> {
                    FactureMedecinItem item = getTableView().getItems().get(getIndex());
                    ouvrirApercuFactureModal(item);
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

        chargerFactures();

        appliquerFiltre();
    }

    private void chargerFactures() {
        try {
            if (SessionManager.getIdMedecin() > 0) {
                toutesLesFactures.setAll(medecinDAO.listerFacturesMedecin(SessionManager.getIdMedecin()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            toutesLesFactures.clear();
        }
    }

    @FXML
    private void handleEmettreFacture() {
        String nomPatient = patientCombo.getValue();
        Integer idMembre = nomPatient != null ? membresIds.get(nomPatient) : null;
        if (idMembre == null || SessionManager.getIdMedecin() <= 0) return;

        int qte = 1;
        int pu = 15000;
        try {
            qte = Math.max(1, Integer.parseInt(quantiteField.getText().trim()));
            pu = Math.max(0, Integer.parseInt(prixField.getText().trim().replace(" ", "")));
        } catch (NumberFormatException ignored) {}

        try {
            medecinDAO.emettreFacture(SessionManager.getIdMedecin(), idMembre, prestationCombo.getValue(), qte * pu);
            chargerFactures();
            appliquerFiltre();
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Erreur lors de l'émission de la facture : " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    private void appliquerFiltre() {
        String filtre = statutFilterCombo.getValue();
        List<FactureMedecinItem> filtres = toutesLesFactures.stream()
                .filter(f -> filtre == null || "Tous les statuts".equals(filtre) || f.getStatut().equalsIgnoreCase(filtre))
                .collect(Collectors.toList());

        PaginationHelper.paginer(facturesTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
        recalculerKPI();
    }

    private void recalculerKPI() {
        int totalAttente = 0, countAttente = 0;
        int totalPaye = 0, countPaye = 0;

        for (FactureMedecinItem f : toutesLesFactures) {
            if ("Payée".equalsIgnoreCase(f.getStatut())) {
                totalPaye += f.getMontantValeur();
                countPaye++;
            } else {
                totalAttente += f.getMontantValeur();
                countAttente++;
            }
        }

        kpiAttenteMontantLabel.setText(formaterFCFA(totalAttente));
        kpiAttenteDetailLabel.setText(countAttente + (countAttente > 1 ? " factures en attente" : " facture en attente"));
        kpiPayeMontantLabel.setText(formaterFCFA(totalPaye));
        kpiPayeDetailLabel.setText(countPaye + (countPaye > 1 ? " factures réglées" : " facture réglée"));
    }

    private void ouvrirApercuFactureModal(FactureMedecinItem f) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (facturesTable.getScene() != null) {
            modal.initOwner(facturesTable.getScene().getWindow());
        }
        modal.setTitle("KENEYA — Aperçu : " + f.getNumero() + ".pdf");

        VBox root = new VBox(16.0);
        root.setPadding(new Insets(20.0));
        root.setStyle("-fx-background-color: #F1F5F9;");

        VBox feuille = new VBox(16.0);
        feuille.setPrefWidth(540.0);
        feuille.setPadding(new Insets(24.0));
        feuille.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 10px; -fx-background-radius: 10px;");

        HBox top = new HBox();
        top.setStyle("-fx-border-color: transparent transparent #E2E8F0 transparent; -fx-border-width: 1px; -fx-padding: 0 0 12px 0;");
        VBox brand = new VBox(2.0);
        Label lLogo = new Label("KENEYA");
        lLogo.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;");
        Label lSub = new Label("Facturation Médicale Certifiée");
        lSub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        brand.getChildren().addAll(lLogo, lSub);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        VBox rightHead = new VBox(4.0);
        rightHead.setAlignment(Pos.TOP_RIGHT);
        Label badge = new Label(f.getStatut());
        badge.getStyleClass().add("Payée".equalsIgnoreCase(f.getStatut()) ? "badge-valide" : "badge-refuse");
        Label lDate = new Label("Émise le : " + f.getDate());
        lDate.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        rightHead.getChildren().addAll(badge, lDate);
        top.getChildren().addAll(brand, sp, rightHead);

        HBox parties = new HBox(24.0);
        VBox colPat = new VBox(2.0);
        HBox.setHgrow(colPat, Priority.ALWAYS);
        Label lPatTit = new Label("PATIENT FACTURÉ");
        lPatTit.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        Label lPatVal = new Label(f.getPatient());
        lPatVal.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label lNum = new Label("Référence : " + f.getNumero());
        lNum.setStyle("-fx-font-size: 11px; -fx-text-fill: #2563EB;");
        colPat.getChildren().addAll(lPatTit, lPatVal, lNum);

        VBox colMed = new VBox(2.0);
        HBox.setHgrow(colMed, Priority.ALWAYS);
        Label lMedTit = new Label("PRATICIEN ÉMETTEUR");
        lMedTit.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        String nomMed = SessionManager.getNomComplet() != null ? SessionManager.getNomComplet() : "Médecin KENEYA";
        String clinMed = "KENEYA";
        try {
            ProfilMedecin pm = medecinDAO.chargerProfilMedecin(SessionManager.getIdMedecin());
            if (pm != null) {
                nomMed = pm.nomComplet();
                clinMed = pm.clinique();
            }
        } catch (Exception ignored) {}
        Label lMedVal = new Label(nomMed);
        lMedVal.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label lClin = new Label(clinMed);
        lClin.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        colMed.getChildren().addAll(lMedTit, lMedVal, lClin);
        parties.getChildren().addAll(colPat, colMed);

        VBox detailBox = new VBox(8.0);
        detailBox.setPadding(new Insets(14.0));
        detailBox.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        Label lPrestTit = new Label("DÉTAIL DE LA PRESTATION");
        lPrestTit.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        HBox lignePrest = new HBox();
        Label lPrestNom = new Label(f.getPrestation());
        lPrestNom.setStyle("-fx-font-size: 13px; -fx-text-fill: #1E293B;");
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        Label lPrestMontant = new Label(f.getMontantTexte());
        lPrestMontant.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;");
        lignePrest.getChildren().addAll(lPrestNom, sp2, lPrestMontant);
        detailBox.getChildren().addAll(lPrestTit, lignePrest);

        feuille.getChildren().addAll(top, parties, detailBox);

        HBox footerButtons = new HBox(10.0);
        footerButtons.setAlignment(Pos.CENTER_RIGHT);

        Button btnImprimer = new Button("Imprimer");
        btnImprimer.getStyleClass().add("bouton-secondaire");
        btnImprimer.setOnAction(e -> {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job != null && job.showPrintDialog(modal)) {
                if (job.printPage(feuille)) job.endJob();
            }
        });

        Button btnMarquerPayee = new Button("Encaisser le règlement");
        btnMarquerPayee.getStyleClass().add("bouton-primaire");
        btnMarquerPayee.setVisible(!"Payée".equalsIgnoreCase(f.getStatut()));
        btnMarquerPayee.setManaged(!"Payée".equalsIgnoreCase(f.getStatut()));
        btnMarquerPayee.setOnAction(e -> {
            try {
                if (f.getIdFacture() > 0) {
                    medecinDAO.encaisserFacture(f.getIdFacture());
                }
                chargerFactures();
                appliquerFiltre();
                modal.close();
            } catch (Exception ex) {
                ex.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Erreur encaissement : " + ex.getMessage(), ButtonType.OK).showAndWait();
            }
        });

        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-secondaire");
        btnFermer.setOnAction(e -> modal.close());

        footerButtons.getChildren().addAll(btnImprimer, btnMarquerPayee, btnFermer);
        root.getChildren().addAll(feuille, footerButtons);

        Scene scene = new Scene(root);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    private static String formaterFCFA(int montant) {
        return String.format(Locale.FRANCE, "%,d FCFA", montant).replace('\u00A0', ' ').replace('\u202F', ' ');
    }

    public static class FactureMedecinItem {
        private final int idFacture;
        private final SimpleStringProperty numero, date, patient, prestation, montantTexte, statut;
        private int montantValeur;

        public FactureMedecinItem(String numero, String date, String patient, String prestation, int montantValeur, String statut) {
            this(0, numero, date, patient, prestation, montantValeur, statut);
        }

        public FactureMedecinItem(int idFacture, String numero, String date, String patient, String prestation, int montantValeur, String statut) {
            this.idFacture = idFacture;
            this.numero = new SimpleStringProperty(numero);
            this.date = new SimpleStringProperty(date);
            this.patient = new SimpleStringProperty(patient);
            this.prestation = new SimpleStringProperty(prestation);
            this.montantValeur = montantValeur;
            this.montantTexte = new SimpleStringProperty(formaterFCFA(montantValeur));
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdFacture() { return idFacture; }

        public String getNumero() { return numero.get(); }
        public String getDate() { return date.get(); }
        public String getPatient() { return patient.get(); }
        public String getPrestation() { return prestation.get(); }
        public String getMontantTexte() { return montantTexte.get(); }
        public int getMontantValeur() { return montantValeur; }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { this.statut.set(s); }

        public SimpleStringProperty numeroProperty() { return numero; }
        public SimpleStringProperty dateProperty() { return date; }
        public SimpleStringProperty patientProperty() { return patient; }
        public SimpleStringProperty prestationProperty() { return prestation; }
        public SimpleStringProperty montantTexteProperty() { return montantTexte; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}