package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.MedecinChoix;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PatientDossiersController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> membreFilterCombo;
    @FXML private ComboBox<String> typeFilterCombo;

    @FXML private TableView<DocumentMedicalItem> dossiersTable;
    @FXML private TableColumn<DocumentMedicalItem, String> colDate;
    @FXML private TableColumn<DocumentMedicalItem, String> colMembre;
    @FXML private TableColumn<DocumentMedicalItem, String> colTitre;
    @FXML private TableColumn<DocumentMedicalItem, String> colType;
    @FXML private TableColumn<DocumentMedicalItem, String> colMedecin;
    @FXML private TableColumn<DocumentMedicalItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final PatientDAO patientDAO = new PatientDAO();
    private final ObservableList<DocumentMedicalItem> tousLesDocuments = FXCollections.observableArrayList();
    private final Map<String, Integer> membresIds = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        ObservableList<String> nomsMembres = FXCollections.observableArrayList("Tous les membres");
        try {
            if (SessionManager.estPatientActif()) {
                for (MembreChoix m : patientDAO.listerMembresFamilleCombo(SessionManager.getIdFamille(), SessionManager.getIdMembre())) {
                    membresIds.put(m.nomComplet(), m.idMembre());
                    nomsMembres.add(m.nomComplet());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        membreFilterCombo.setItems(nomsMembres);
        membreFilterCombo.setValue("Tous les membres");

        typeFilterCombo.setItems(FXCollections.observableArrayList("Toutes catégories", "Ordonnance", "Bilan sanguin", "Compte-rendu"));
        typeFilterCombo.setValue("Toutes catégories");

        colDate.setCellValueFactory(d -> d.getValue().dateProperty());
        colMembre.setCellValueFactory(d -> d.getValue().membreProperty());
        colTitre.setCellValueFactory(d -> d.getValue().titreProperty());
        colType.setCellValueFactory(d -> d.getValue().typeProperty());
        colMedecin.setCellValueFactory(d -> d.getValue().medecinProperty());

        colTitre.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String t, boolean empty) {
                super.updateItem(t, empty);
                if (empty || t == null) { setText(null); return; }
                setText(t);
                setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnConsulter = new Button("Consulter");

            {
                btnConsulter.getStyleClass().add("bouton-secondaire");
                btnConsulter.setStyle("-fx-padding: 4px 12px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnConsulter.setOnAction(e -> ouvrirApercuDocument(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnConsulter);
            }
        });

        chargerDossiers();

        searchField.textProperty().addListener((obs, o, n) -> appliquerFiltres());
        membreFilterCombo.setOnAction(e -> appliquerFiltres());
        typeFilterCombo.setOnAction(e -> appliquerFiltres());

        appliquerFiltres();
    }

    private void chargerDossiers() {
        try {
            if (SessionManager.estPatientActif()) {
                tousLesDocuments.setAll(patientDAO.listerDossiersFamille(SessionManager.getIdFamille(), SessionManager.getIdMembre()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            tousLesDocuments.clear();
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
        String q = normaliser(searchField.getText());
        String membre = membreFilterCombo.getValue();
        String type = typeFilterCombo.getValue();

        List<DocumentMedicalItem> filtres = tousLesDocuments.stream()
                .filter(d -> q.isEmpty()
                        || normaliser(d.getTitre()).contains(q)
                        || normaliser(d.getMedecin()).contains(q)
                        || normaliser(d.getMembre()).contains(q))
                .filter(d -> membre == null || "Tous les membres".equals(membre) || normaliser(d.getMembre()).equals(normaliser(membre)))
                .filter(d -> type == null || "Toutes catégories".equals(type) || normaliser(d.getType()).equals(normaliser(type)))
                .collect(Collectors.toList());

        PaginationHelper.paginer(dossiersTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    @FXML
    private void handleAjouterDocument() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (dossiersTable.getScene() != null) modal.initOwner(dossiersTable.getScene().getWindow());
        modal.setTitle("KENEYA — Ajouter un document médical");

        VBox box = new VBox(12.0);
        box.setPrefWidth(430.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Importer un document médical");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        ComboBox<String> cbMembre = new ComboBox<>(FXCollections.observableArrayList(membresIds.keySet()));
        if (!cbMembre.getItems().isEmpty()) {
            cbMembre.setValue(cbMembre.getItems().get(0));
        }
        cbMembre.setMaxWidth(Double.MAX_VALUE);
        cbMembre.setPrefHeight(36.0);

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("Ordonnance", "Bilan sanguin", "Compte-rendu"));
        cbType.setValue("Ordonnance");
        cbType.setMaxWidth(Double.MAX_VALUE);
        cbType.setPrefHeight(36.0);

        TextField tfTitre = new TextField();
        tfTitre.setPromptText("Intitulé du document");
        tfTitre.setPrefHeight(36.0);
        tfTitre.getStyleClass().add("champ-texte");

        ComboBox<String> cbMedecin = new ComboBox<>();
        try {
            for (MedecinChoix med : patientDAO.listerMedecinsValides()) {
                cbMedecin.getItems().add(med.nomComplet());
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        if (!cbMedecin.getItems().isEmpty()) {
            cbMedecin.setValue(cbMedecin.getItems().get(0));
        }
        cbMedecin.setMaxWidth(Double.MAX_VALUE);
        cbMedecin.setPrefHeight(36.0);

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button("Enregistrer");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            String t = tfTitre.getText().trim();
            Integer idMembre = cbMembre.getValue() != null ? membresIds.get(cbMembre.getValue()) : null;
            String medNom = cbMedecin.getValue() != null ? cbMedecin.getValue() : "";
            if (!t.isEmpty() && idMembre != null && SessionManager.estPatientActif()) {
                try {
                    patientDAO.ajouterCompteRenduDossier(SessionManager.getIdFamille(), idMembre, t, cbType.getValue(), medNom);
                    chargerDossiers();
                    appliquerFiltres();
                    modal.close();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    new Alert(Alert.AlertType.ERROR, "Erreur enregistrement document : " + ex.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Membre"), cbMembre,
                new Label("Catégorie"), cbType,
                new Label("Intitulé"), tfTitre,
                new Label("Praticien"), cbMedecin,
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

    private void ouvrirApercuDocument(DocumentMedicalItem d) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (dossiersTable.getScene() != null) modal.initOwner(dossiersTable.getScene().getWindow());
        modal.setTitle("KENEYA — " + d.getTitre());

        VBox box = new VBox(14.0);
        box.setPrefWidth(450.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label(d.getTitre());
        titre.setWrapText(true);
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        VBox contenu = new VBox(8.0);
        contenu.setPadding(new Insets(14.0));
        contenu.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        Label obs = new Label("Observations : " + d.contenu);
        obs.setWrapText(true);
        contenu.getChildren().addAll(
                new Label("Patient : " + d.getMembre()),
                new Label("Catégorie : " + d.getType()),
                new Label("Praticien : " + d.getMedecin()),
                new Label("Date : " + d.getDate()),
                obs
        );

        HBox actions = new HBox();
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-primaire");
        btnFermer.setOnAction(e -> modal.close());
        actions.getChildren().add(btnFermer);

        box.getChildren().addAll(titre, contenu, actions);
        Scene scene = new Scene(box);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    public static class DocumentMedicalItem {
        private final SimpleStringProperty date, membre, titre, type, medecin;
        final String contenu;

        public DocumentMedicalItem(String date, String membre, String titre, String type, String medecin, String contenu) {
            this.date = new SimpleStringProperty(date);
            this.membre = new SimpleStringProperty(membre);
            this.titre = new SimpleStringProperty(titre);
            this.type = new SimpleStringProperty(type);
            this.medecin = new SimpleStringProperty(medecin);
            this.contenu = contenu;
        }

        public String getDate() { return date.get(); }
        public String getMembre() { return membre.get(); }
        public String getTitre() { return titre.get(); }
        public String getType() { return type.get(); }
        public String getMedecin() { return medecin.get(); }

        public SimpleStringProperty dateProperty() { return date; }
        public SimpleStringProperty membreProperty() { return membre; }
        public SimpleStringProperty titreProperty() { return titre; }
        public SimpleStringProperty typeProperty() { return type; }
        public SimpleStringProperty medecinProperty() { return medecin; }
    }
}