package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.AdminDAO;
import com.bigfive.keneya.util.PaginationHelper;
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
import java.util.List;
import java.util.stream.Collectors;

public class AdminCliniquesController {

    @FXML private TextField searchCliniqueField;
    @FXML private TableView<CliniqueItem> cliniquesTable;
    @FXML private TableColumn<CliniqueItem, String> colClinique;
    @FXML private TableColumn<CliniqueItem, String> colVille;
    @FXML private TableColumn<CliniqueItem, String> colCommune;
    @FXML private TableColumn<CliniqueItem, String> colAdresse;
    @FXML private TableColumn<CliniqueItem, String> colTelephone;
    @FXML private TableColumn<CliniqueItem, String> colStatut;
    @FXML private TableColumn<CliniqueItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final AdminDAO adminDAO = new AdminDAO();
    private final ObservableList<CliniqueItem> cliniques = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colClinique.setCellValueFactory(d -> d.getValue().cliniqueProperty());
        colVille.setCellValueFactory(d -> d.getValue().villeProperty());
        colCommune.setCellValueFactory(d -> d.getValue().communeProperty());
        colAdresse.setCellValueFactory(d -> d.getValue().adresseProperty());
        colTelephone.setCellValueFactory(d -> d.getValue().telephoneProperty());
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
                badge.getStyleClass().add("Actif".equalsIgnoreCase(statut) ? "badge-valide" : "badge-refuse");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnMod = new Button("Modifier");

            {
                btnMod.setStyle("-fx-background-color: transparent; -fx-text-fill: #334155; -fx-font-size: 12px; -fx-cursor: hand; -fx-padding: 3px 6px;");
                btnMod.setOnAction(e -> ouvrirModalClinique(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnMod);
            }
        });

        chargerCliniques();

        if (searchCliniqueField != null) {
            searchCliniqueField.textProperty().addListener((obs, oldVal, newVal) -> rafraichirTable());
        }

        rafraichirTable();
    }

    private void chargerCliniques() {
        try {
            cliniques.setAll(adminDAO.listerCliniques());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAjouterClinique() {
        ouvrirModalClinique(null);
    }

    private void ouvrirModalClinique(CliniqueItem existant) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (cliniquesTable.getScene() != null) {
            modal.initOwner(cliniquesTable.getScene().getWindow());
        }
        modal.setTitle(existant == null ? "KENEYA — Ajouter une clinique" : "KENEYA — Modifier la clinique");

        VBox box = new VBox(12.0);
        box.setPrefWidth(440.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label(existant == null ? "Ajouter une clinique partenaire" : "Modifier la clinique");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        TextField tfNom = creerChamp(existant == null ? "" : existant.getClinique(), "Nom de l'établissement");
        TextField tfVille = creerChamp(existant == null ? "Abidjan" : existant.getVille(), "Ville");
        TextField tfCommune = creerChamp(existant == null ? "Cocody" : existant.getCommune(), "Commune");
        TextField tfAdresse = creerChamp(existant == null ? "" : existant.getAdresse(), "Adresse complète");
        TextField tfTel = creerChamp(existant == null ? "" : existant.getTelephone(), "+225 27 22 ...");

        ComboBox<String> cbStatut = new ComboBox<>(FXCollections.observableArrayList("Actif", "Inactif"));
        cbStatut.setValue(existant == null ? "Actif" : existant.getStatut());
        cbStatut.setMaxWidth(Double.MAX_VALUE);
        cbStatut.setPrefHeight(36.0);

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button("Enregistrer");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            String n = tfNom.getText().trim();
            if (!n.isEmpty()) {
                try {
                    int id = existant == null ? 0 : existant.getIdClinique();
                    adminDAO.enregistrerClinique(id, n, tfVille.getText().trim(), tfCommune.getText().trim(),
                            tfAdresse.getText().trim(), tfTel.getText().trim(), cbStatut.getValue());
                    chargerCliniques();
                    rafraichirTable();
                    modal.close();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    new Alert(Alert.AlertType.ERROR, "Erreur clinique : " + ex.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Clinique"), tfNom,
                new Label("Ville"), tfVille,
                new Label("Commune"), tfCommune,
                new Label("Adresse"), tfAdresse,
                new Label("Téléphone"), tfTel,
                new Label("Statut"), cbStatut,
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

    private TextField creerChamp(String val, String prompt) {
        TextField tf = new TextField(val);
        tf.setPromptText(prompt);
        tf.setPrefHeight(36.0);
        tf.getStyleClass().add("champ-texte");
        return tf;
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

    private void rafraichirTable() {
        String q = (searchCliniqueField != null) ? normaliser(searchCliniqueField.getText()) : "";
        List<CliniqueItem> filtres = cliniques.stream()
                .filter(c -> q.isEmpty()
                        || normaliser(c.getClinique()).contains(q)
                        || normaliser(c.getVille()).contains(q)
                        || normaliser(c.getCommune()).contains(q)
                        || normaliser(c.getAdresse()).contains(q)
                        || normaliser(c.getTelephone()).contains(q)
                        || normaliser(c.getStatut()).contains(q))
                .collect(Collectors.toList());

        PaginationHelper.paginer(cliniquesTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    public static class CliniqueItem {
        private final int idClinique;
        private final SimpleStringProperty clinique, ville, commune, adresse, telephone, statut;

        public CliniqueItem(String clinique, String ville, String commune, String adresse, String telephone, String statut) {
            this(0, clinique, ville, commune, adresse, telephone, statut);
        }

        public CliniqueItem(int idClinique, String clinique, String ville, String commune, String adresse, String telephone, String statut) {
            this.idClinique = idClinique;
            this.clinique = new SimpleStringProperty(clinique);
            this.ville = new SimpleStringProperty(ville);
            this.commune = new SimpleStringProperty(commune);
            this.adresse = new SimpleStringProperty(adresse);
            this.telephone = new SimpleStringProperty(telephone);
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdClinique() { return idClinique; }

        public String getClinique() { return clinique.get(); }
        public void setClinique(String v) { clinique.set(v); }
        public String getVille() { return ville.get(); }
        public void setVille(String v) { ville.set(v); }
        public String getCommune() { return commune.get(); }
        public void setCommune(String v) { commune.set(v); }
        public String getAdresse() { return adresse.get(); }
        public void setAdresse(String v) { adresse.set(v); }
        public String getTelephone() { return telephone.get(); }
        public void setTelephone(String v) { telephone.set(v); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String v) { statut.set(v); }

        public SimpleStringProperty cliniqueProperty() { return clinique; }
        public SimpleStringProperty villeProperty() { return ville; }
        public SimpleStringProperty communeProperty() { return commune; }
        public SimpleStringProperty adresseProperty() { return adresse; }
        public SimpleStringProperty telephoneProperty() { return telephone; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}