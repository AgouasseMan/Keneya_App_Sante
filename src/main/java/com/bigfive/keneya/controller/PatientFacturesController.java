package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.MembreChoix;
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
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class PatientFacturesController {

    @FXML private Label kpiAttenteMontantLabel;
    @FXML private Label kpiAttenteDetailLabel;
    @FXML private Label kpiPayeMontantLabel;
    @FXML private Label kpiPayeDetailLabel;

    @FXML private TextField searchFactureField;
    @FXML private ComboBox<String> membreFilterCombo;
    @FXML private ComboBox<String> statutFilterCombo;

    @FXML private TableView<FacturePatientItem> facturesTable;
    @FXML private TableColumn<FacturePatientItem, String> colNumero;
    @FXML private TableColumn<FacturePatientItem, String> colDate;
    @FXML private TableColumn<FacturePatientItem, String> colMembre;
    @FXML private TableColumn<FacturePatientItem, String> colPraticien;
    @FXML private TableColumn<FacturePatientItem, String> colPrestation;
    @FXML private TableColumn<FacturePatientItem, String> colMontant;
    @FXML private TableColumn<FacturePatientItem, String> colStatut;
    @FXML private TableColumn<FacturePatientItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final PatientDAO patientDAO = new PatientDAO();
    private final ObservableList<FacturePatientItem> toutesLesFactures = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        ObservableList<String> nomsMembres = FXCollections.observableArrayList("Tous les membres");
        try {
            if (SessionManager.estPatientActif()) {
                for (MembreChoix m : patientDAO.listerMembresFamilleCombo(SessionManager.getIdFamille(), SessionManager.getIdMembre())) {
                    nomsMembres.add(m.nomComplet());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        membreFilterCombo.setItems(nomsMembres);
        membreFilterCombo.setValue("Tous les membres");

        statutFilterCombo.setItems(FXCollections.observableArrayList("Tous les statuts", "À payer", "Payée"));
        statutFilterCombo.setValue("Tous les statuts");

        colNumero.setCellValueFactory(d -> d.getValue().numeroProperty());
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());
        colMembre.setCellValueFactory(d -> d.getValue().membreProperty());
        colPraticien.setCellValueFactory(d -> d.getValue().praticienProperty());
        colPrestation.setCellValueFactory(d -> d.getValue().prestationProperty());
        colMontant.setCellValueFactory(d -> d.getValue().montantTexteProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colNumero.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String num, boolean empty) {
                super.updateItem(num, empty);
                if (empty || num == null) { setText(null); return; }
                setText(num);
                setStyle("-fx-text-fill: #2563EB; -fx-font-weight: bold;");
            }
        });

        colMontant.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null) { setText(null); return; }
                setText(m);
                setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
            }
        });

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) { setGraphic(null); return; }
                Label badge = new Label(statut);
                badge.getStyleClass().add("Payée".equalsIgnoreCase(statut) ? "badge-valide" : "badge-refuse");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnVoir = new Button("Détails");
            private final Button btnPayer = new Button("Payer");

            {
                btnVoir.getStyleClass().add("bouton-secondaire");
                btnVoir.setStyle("-fx-padding: 4px 10px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnPayer.getStyleClass().add("bouton-primaire");
                btnPayer.setStyle("-fx-padding: 4px 10px; -fx-font-size: 11px; -fx-cursor: hand;");

                btnVoir.setOnAction(e -> ouvrirDetailFacture(getTableView().getItems().get(getIndex())));
                btnPayer.setOnAction(e -> payerFacture(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    FacturePatientItem f = getTableView().getItems().get(getIndex());
                    boolean aPayer = !"Payée".equalsIgnoreCase(f.getStatut());
                    btnPayer.setVisible(aPayer);
                    btnPayer.setManaged(aPayer);
                    HBox box = new HBox(6.0, btnVoir, btnPayer);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                }
            }
        });

        chargerFactures();

        if (searchFactureField != null) {
            searchFactureField.textProperty().addListener((obs, ancienVal, nouveauVal) -> appliquerFiltres());
        }
        membreFilterCombo.setOnAction(e -> appliquerFiltres());
        statutFilterCombo.setOnAction(e -> appliquerFiltres());

        appliquerFiltres();
    }

    private void chargerFactures() {
        try {
            if (SessionManager.estPatientActif()) {
                toutesLesFactures.setAll(patientDAO.listerFacturesFamille(SessionManager.getIdFamille(), SessionManager.getIdMembre()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            toutesLesFactures.clear();
        }
    }

    private void payerFacture(FacturePatientItem f) {
        if (f == null) return;
        ChoiceDialog<String> modeDlg = new ChoiceDialog<>("Wave", List.of("Wave", "Orange Money", "Carte", "Espèces"));
        modeDlg.setTitle("KENEYA — Paiement de facture");
        modeDlg.setHeaderText("Régler " + f.getNumero() + " (" + f.getMontantTexte() + ")");
        modeDlg.setContentText("Mode de paiement :");
        modeDlg.showAndWait().ifPresent(mode -> {
            try {
                if (f.getIdFacture() > 0) {
                    patientDAO.payerFacture(f.getIdFacture(), mode);
                }
                chargerFactures();
                appliquerFiltres();
            } catch (Exception ex) {
                ex.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Erreur paiement : " + ex.getMessage(), ButtonType.OK).showAndWait();
            }
        });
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
        String statut = statutFilterCombo.getValue();
        String recherche = (searchFactureField != null) ? normaliser(searchFactureField.getText()) : "";

        List<FacturePatientItem> filtres = toutesLesFactures.stream()
                .filter(f -> membre == null || "Tous les membres".equals(membre) || normaliser(f.getMembre()).equals(normaliser(membre)))
                .filter(f -> statut == null || "Tous les statuts".equals(statut) || normaliser(f.getStatut()).equals(normaliser(statut)))
                .filter(f -> recherche.isEmpty()
                        || normaliser(f.getNumero()).contains(recherche)
                        || normaliser(f.getDate()).contains(recherche)
                        || normaliser(f.getMembre()).contains(recherche)
                        || normaliser(f.getPraticien()).contains(recherche)
                        || normaliser(f.getPrestation()).contains(recherche)
                        || normaliser(f.getMontantTexte()).contains(recherche)
                        || normaliser(f.getStatut()).contains(recherche))
                .collect(Collectors.toList());

        PaginationHelper.paginer(facturesTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
        recalculerKPI();
    }

    private void recalculerKPI() {
        int totalAttente = 0, countAttente = 0, totalPaye = 0, countPaye = 0;
        for (FacturePatientItem f : toutesLesFactures) {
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

    private void ouvrirDetailFacture(FacturePatientItem f) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (facturesTable.getScene() != null) modal.initOwner(facturesTable.getScene().getWindow());
        modal.setTitle("KENEYA — Facture " + f.getNumero());

        VBox box = new VBox(14.0);
        box.setPrefWidth(430.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Facture " + f.getNumero());
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        VBox infos = new VBox(8.0);
        infos.setPadding(new Insets(14.0));
        infos.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        infos.getChildren().addAll(
                new Label("Patient concerné : " + f.getMembre()),
                new Label("Praticien : " + f.getPraticien()),
                new Label("Prestation : " + f.getPrestation()),
                new Label("Date d'émission : " + f.getDate()),
                new Label("Montant total : " + f.getMontantTexte()),
                new Label("Statut : " + f.getStatut())
        );

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-secondaire");
        btnFermer.setOnAction(e -> modal.close());

        Button btnRegler = new Button("Régler maintenant");
        btnRegler.getStyleClass().add("bouton-primaire");
        btnRegler.setVisible(!"Payée".equalsIgnoreCase(f.getStatut()));
        btnRegler.setManaged(!"Payée".equalsIgnoreCase(f.getStatut()));
        btnRegler.setOnAction(e -> {
            payerFacture(f);
            modal.close();
        });

        actions.getChildren().addAll(btnFermer, btnRegler);
        box.getChildren().addAll(titre, infos, actions);

        Scene scene = new Scene(box);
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

    public static class FacturePatientItem {
        private final int idFacture;
        private final SimpleStringProperty numero, date, membre, praticien, prestation, montantTexte, statut;
        private final int montantValeur;

        public FacturePatientItem(String numero, String date, String membre, String praticien, String prestation, int montantValeur, String statut) {
            this(0, numero, date, membre, praticien, prestation, montantValeur, statut);
        }

        public FacturePatientItem(int idFacture, String numero, String date, String membre, String praticien, String prestation, int montantValeur, String statut) {
            this.idFacture = idFacture;
            this.numero = new SimpleStringProperty(numero);
            this.date = new SimpleStringProperty(date);
            this.membre = new SimpleStringProperty(membre);
            this.praticien = new SimpleStringProperty(praticien);
            this.prestation = new SimpleStringProperty(prestation);
            this.montantValeur = montantValeur;
            this.montantTexte = new SimpleStringProperty(formaterFCFA(montantValeur));
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdFacture() { return idFacture; }

        public String getNumero() { return numero.get(); }
        public String getDate() { return date.get(); }
        public String getMembre() { return membre.get(); }
        public String getPraticien() { return praticien.get(); }
        public String getPrestation() { return prestation.get(); }
        public String getMontantTexte() { return montantTexte.get(); }
        public int getMontantValeur() { return montantValeur; }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { this.statut.set(s); }

        public SimpleStringProperty numeroProperty() { return numero; }
        public SimpleStringProperty dateProperty() { return date; }
        public SimpleStringProperty membreProperty() { return membre; }
        public SimpleStringProperty praticienProperty() { return praticien; }
        public SimpleStringProperty prestationProperty() { return prestation; }
        public SimpleStringProperty montantTexteProperty() { return montantTexte; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}