package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.PatientDAO.MembreChoix;
import com.bigfive.keneya.service.VaccinationService;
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

public class PatientVaccinationsController {

    @FXML private TextField searchVaccinField;
    @FXML private ComboBox<String> membreFilterCombo;
    @FXML private ComboBox<String> statutFilterCombo;

    @FXML private TableView<VaccinItem> vaccinsTable;
    @FXML private TableColumn<VaccinItem, String> colMembre;
    @FXML private TableColumn<VaccinItem, String> colVaccin;
    @FXML private TableColumn<VaccinItem, String> colDose;
    @FXML private TableColumn<VaccinItem, String> colDate;
    @FXML private TableColumn<VaccinItem, String> colRappel;
    @FXML private TableColumn<VaccinItem, String> colStatut;
    @FXML private TableColumn<VaccinItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final VaccinationService vaccinationService = new VaccinationService();
    private final ObservableList<VaccinItem> tousLesVaccins = FXCollections.observableArrayList();
    private final Map<String, Integer> membresIds = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        chargerMembresCombo();
        membreFilterCombo.setValue("Tous les membres");

        statutFilterCombo.setItems(FXCollections.observableArrayList("Tous les statuts", "À jour", "Rappel prévu"));
        statutFilterCombo.setValue("Tous les statuts");

        colMembre.setCellValueFactory(d -> d.getValue().membreProperty());
        colVaccin.setCellValueFactory(d -> d.getValue().vaccinProperty());
        colDose.setCellValueFactory(d -> d.getValue().doseProperty());
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());
        colRappel.setCellValueFactory(d -> d.getValue().rappelProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                if (empty || statut == null) { setGraphic(null); return; }
                Label badge = new Label(statut);
                badge.getStyleClass().add("À jour".equalsIgnoreCase(statut) ? "badge-valide" : "badge-attente");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnValider = new Button("Marquer fait");

            {
                btnValider.getStyleClass().add("bouton-secondaire");
                btnValider.setStyle("-fx-padding: 4px 10px; -fx-font-size: 11px; -fx-cursor: hand;");
                btnValider.setOnAction(e -> {
                    VaccinItem v = getTableView().getItems().get(getIndex());
                    try {
                        if (v.getIdVaccin() > 0) {
                            vaccinationService.marquerVaccinFait(v.getIdVaccin());
                        }
                        chargerVaccins();
                        appliquerFiltres();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        new Alert(Alert.AlertType.ERROR, "Erreur mise à jour vaccin : " + ex.getMessage(), ButtonType.OK).showAndWait();
                    }
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    VaccinItem v = getTableView().getItems().get(getIndex());
                    boolean rappel = !"À jour".equalsIgnoreCase(v.getStatut());
                    setGraphic(rappel ? btnValider : null);
                }
            }
        });

        chargerVaccins();

        if (searchVaccinField != null) {
            searchVaccinField.textProperty().addListener((obs, ancienVal, nouveauVal) -> appliquerFiltres());
        }
        membreFilterCombo.setOnAction(e -> appliquerFiltres());
        statutFilterCombo.setOnAction(e -> appliquerFiltres());

        appliquerFiltres();
    }

    private void chargerMembresCombo() {
        membresIds.clear();
        ObservableList<String> noms = FXCollections.observableArrayList("Tous les membres");
        try {
            if (SessionManager.getIdFamille() > 0) {
                for (MembreChoix m : vaccinationService.listerMembresFamille(SessionManager.getIdFamille())) {
                    membresIds.put(m.nomComplet(), m.idMembre());
                    noms.add(m.nomComplet());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        membreFilterCombo.setItems(noms);
    }

    private void chargerVaccins() {
        try {
            if (SessionManager.getIdFamille() > 0) {
                tousLesVaccins.setAll(vaccinationService.listerVaccinationsFamille(SessionManager.getIdFamille()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            tousLesVaccins.clear();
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
        String statut = statutFilterCombo.getValue();
        String recherche = (searchVaccinField != null) ? normaliser(searchVaccinField.getText()) : "";

        List<VaccinItem> filtres = tousLesVaccins.stream()
                .filter(v -> membre == null || "Tous les membres".equals(membre) || normaliser(v.getMembre()).equals(normaliser(membre)))
                .filter(v -> statut == null || "Tous les statuts".equals(statut) || normaliser(v.getStatut()).equals(normaliser(statut)))
                .filter(v -> recherche.isEmpty()
                        || normaliser(v.getMembre()).contains(recherche)
                        || normaliser(v.getVaccin()).contains(recherche)
                        || normaliser(v.getDose()).contains(recherche)
                        || normaliser(v.getDate()).contains(recherche)
                        || normaliser(v.getRappel()).contains(recherche)
                        || normaliser(v.getStatut()).contains(recherche))
                .collect(Collectors.toList());

        PaginationHelper.paginer(vaccinsTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    @FXML
    private void handleAjouterVaccin() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (vaccinsTable.getScene() != null) modal.initOwner(vaccinsTable.getScene().getWindow());
        modal.setTitle("KENEYA — Enregistrer une vaccination");

        VBox box = new VBox(12.0);
        box.setPrefWidth(420.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Ajouter un vaccin au carnet");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        ComboBox<String> cbMembre = new ComboBox<>(FXCollections.observableArrayList(membresIds.keySet()));
        if (!cbMembre.getItems().isEmpty()) {
            cbMembre.setValue(cbMembre.getItems().get(0));
        }
        cbMembre.setMaxWidth(Double.MAX_VALUE);
        cbMembre.setPrefHeight(36.0);

        TextField tfVaccin = new TextField();
        tfVaccin.setPromptText("Ex : Hépatite B, BCG...");
        tfVaccin.setPrefHeight(36.0);
        tfVaccin.getStyleClass().add("champ-texte");

        TextField tfDose = new TextField("Dose 1");
        tfDose.setPrefHeight(36.0);
        tfDose.getStyleClass().add("champ-texte");

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button("Enregistrer");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            String nomV = tfVaccin.getText().trim();
            Integer idMembre = cbMembre.getValue() != null ? membresIds.get(cbMembre.getValue()) : null;
            if (!nomV.isEmpty() && idMembre != null) {
                try {
                    vaccinationService.ajouterVaccination(idMembre, nomV, tfDose.getText().trim());
                    chargerVaccins();
                    appliquerFiltres();
                    modal.close();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    new Alert(Alert.AlertType.ERROR, "Erreur ajout vaccin : " + ex.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Membre"), cbMembre,
                new Label("Nom du vaccin"), tfVaccin,
                new Label("Dose"), tfDose,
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

    public static class VaccinItem {
        private final int idVaccin;
        private final SimpleStringProperty membre, vaccin, dose, date, rappel, statut;

        public VaccinItem(String membre, String vaccin, String dose, String date, String rappel, String statut) {
            this(0, membre, vaccin, dose, date, rappel, statut);
        }

        public VaccinItem(int idVaccin, String membre, String vaccin, String dose, String date, String rappel, String statut) {
            this.idVaccin = idVaccin;
            this.membre = new SimpleStringProperty(membre);
            this.vaccin = new SimpleStringProperty(vaccin);
            this.dose = new SimpleStringProperty(dose);
            this.date = new SimpleStringProperty(date);
            this.rappel = new SimpleStringProperty(rappel);
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdVaccin() { return idVaccin; }

        public String getMembre() { return membre.get(); }
        public String getVaccin() { return vaccin.get(); }
        public String getDose() { return dose.get(); }
        public String getDate() { return date.get(); }
        public void setDate(String v) { date.set(v); }
        public String getRappel() { return rappel.get(); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { statut.set(s); }

        public SimpleStringProperty membreProperty() { return membre; }
        public SimpleStringProperty vaccinProperty() { return vaccin; }
        public SimpleStringProperty doseProperty() { return dose; }
        public SimpleStringProperty dateProperty() { return date; }
        public SimpleStringProperty rappelProperty() { return rappel; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}