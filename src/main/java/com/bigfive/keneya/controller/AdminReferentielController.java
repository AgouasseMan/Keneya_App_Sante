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

public class AdminReferentielController {

    @FXML private TextField searchSpecField;
    @FXML private TableView<SpecialiteItem> specialitesTable;
    @FXML private TableColumn<SpecialiteItem, String> colSpecNom;
    @FXML private TableColumn<SpecialiteItem, String> colSpecDesc;
    @FXML private TableColumn<SpecialiteItem, String> colSpecStatut;
    @FXML private TableColumn<SpecialiteItem, String> colSpecActions;
    @FXML private Label specPaginationLabel;
    @FXML private HBox specPaginationButtonsBox;

    @FXML private TextField searchClinField;
    @FXML private TableView<CliniqueRefItem> cliniquesTable;
    @FXML private TableColumn<CliniqueRefItem, String> colClinNom;
    @FXML private TableColumn<CliniqueRefItem, String> colClinVille;
    @FXML private TableColumn<CliniqueRefItem, String> colClinCommune;
    @FXML private TableColumn<CliniqueRefItem, String> colClinAdresse;
    @FXML private TableColumn<CliniqueRefItem, String> colClinTel;
    @FXML private TableColumn<CliniqueRefItem, String> colClinStatut;
    @FXML private TableColumn<CliniqueRefItem, String> colClinActions;
    @FXML private Label clinPaginationLabel;
    @FXML private HBox clinPaginationButtonsBox;

    private final AdminDAO adminDAO = new AdminDAO();
    private final ObservableList<SpecialiteItem> specialites = FXCollections.observableArrayList();
    private final ObservableList<CliniqueRefItem> cliniques = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        initialiserTableSpecialites();
        initialiserTableCliniques();

        if (searchSpecField != null) {
            searchSpecField.textProperty().addListener((obs, oldVal, newVal) -> rafraichirTableSpecialites());
        }
        if (searchClinField != null) {
            searchClinField.textProperty().addListener((obs, oldVal, newVal) -> rafraichirTableCliniques());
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

    private void initialiserTableSpecialites() {
        colSpecNom.setCellValueFactory(d -> d.getValue().nomProperty());
        colSpecDesc.setCellValueFactory(d -> d.getValue().descriptionProperty());
        colSpecStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colSpecStatut.setCellFactory(col -> new TableCell<>() {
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

        colSpecActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnMod = new Button("Modifier");

            {
                btnMod.setStyle("-fx-background-color: transparent; -fx-text-fill: #334155; -fx-font-size: 12px; -fx-cursor: hand; -fx-padding: 3px 6px;");
                btnMod.setOnAction(e -> ouvrirModalSpecialite(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnMod);
            }
        });

        chargerSpecialites();

        rafraichirTableSpecialites();
    }

    private void chargerSpecialites() {
        try {
            specialites.setAll(adminDAO.listerSpecialites());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initialiserTableCliniques() {
        colClinNom.setCellValueFactory(d -> d.getValue().nomProperty());
        colClinVille.setCellValueFactory(d -> d.getValue().villeProperty());
        colClinCommune.setCellValueFactory(d -> d.getValue().communeProperty());
        colClinAdresse.setCellValueFactory(d -> d.getValue().adresseProperty());
        colClinTel.setCellValueFactory(d -> d.getValue().telephoneProperty());
        colClinStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colClinStatut.setCellFactory(col -> new TableCell<>() {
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

        colClinActions.setCellFactory(col -> new TableCell<>() {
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

        rafraichirTableCliniques();
    }

    private void chargerCliniques() {
        try {
            cliniques.setAll(adminDAO.listerCliniquesRef());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAjouterSpecialite() {
        ouvrirModalSpecialite(null);
    }

    @FXML
    private void handleAjouterClinique() {
        ouvrirModalClinique(null);
    }

    private void ouvrirModalSpecialite(SpecialiteItem existant) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (specialitesTable.getScene() != null) {
            modal.initOwner(specialitesTable.getScene().getWindow());
        }
        modal.setTitle(existant == null ? "KENEYA — Nouvelle spécialité" : "KENEYA — Modifier la spécialité");

        VBox box = new VBox(14.0);
        box.setPrefWidth(420.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label(existant == null ? "Ajouter une spécialité médicale" : "Modifier la spécialité");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        TextField tfNom = new TextField(existant == null ? "" : existant.getNom());
        tfNom.setPromptText("Ex : Gynécologie");
        tfNom.setPrefHeight(36.0);
        tfNom.getStyleClass().add("champ-texte");

        TextField tfDesc = new TextField(existant == null ? "" : existant.getDescription());
        tfDesc.setPromptText("Description de la spécialité");
        tfDesc.setPrefHeight(36.0);
        tfDesc.getStyleClass().add("champ-texte");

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
            String d = tfDesc.getText().trim();
            if (!n.isEmpty()) {
                try {
                    int id = existant == null ? 0 : existant.getIdSpecialite();
                    adminDAO.enregistrerSpecialite(id, n, d.isEmpty() ? "Suivi spécialisé" : d, cbStatut.getValue());
                    chargerSpecialites();
                    rafraichirTableSpecialites();
                    modal.close();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    new Alert(Alert.AlertType.ERROR, "Erreur spécialité : " + ex.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Nom de la spécialité"), tfNom,
                new Label("Description"), tfDesc,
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

    private void ouvrirModalClinique(CliniqueRefItem existant) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (cliniquesTable.getScene() != null) {
            modal.initOwner(cliniquesTable.getScene().getWindow());
        }
        modal.setTitle(existant == null ? "KENEYA — Nouvelle clinique" : "KENEYA — Modifier la clinique");

        VBox box = new VBox(12.0);
        box.setPrefWidth(440.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label(existant == null ? "Ajouter une clinique partenaire" : "Modifier la clinique");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        TextField tfNom = creerChamp(existant == null ? "" : existant.getNom(), "Nom de l'établissement");
        TextField tfVille = creerChamp(existant == null ? "Abidjan" : existant.getVille(), "Ville");
        TextField tfCommune = creerChamp(existant == null ? "Cocody" : existant.getCommune(), "Commune");
        TextField tfAdresse = creerChamp(existant == null ? "" : existant.getAdresse(), "Adresse");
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
                    rafraichirTableCliniques();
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

    private void rafraichirTableSpecialites() {
        String q = (searchSpecField != null) ? normaliser(searchSpecField.getText()) : "";
        List<SpecialiteItem> filtres = specialites.stream()
                .filter(s -> q.isEmpty()
                        || normaliser(s.getNom()).contains(q)
                        || normaliser(s.getDescription()).contains(q)
                        || normaliser(s.getStatut()).contains(q))
                .collect(Collectors.toList());

        PaginationHelper.paginer(specialitesTable, filtres, specPaginationLabel, specPaginationButtonsBox, 8, 1);
    }

    private void rafraichirTableCliniques() {
        String q = (searchClinField != null) ? normaliser(searchClinField.getText()) : "";
        List<CliniqueRefItem> filtres = cliniques.stream()
                .filter(c -> q.isEmpty()
                        || normaliser(c.getNom()).contains(q)
                        || normaliser(c.getVille()).contains(q)
                        || normaliser(c.getCommune()).contains(q)
                        || normaliser(c.getAdresse()).contains(q)
                        || normaliser(c.getTelephone()).contains(q)
                        || normaliser(c.getStatut()).contains(q))
                .collect(Collectors.toList());

        PaginationHelper.paginer(cliniquesTable, filtres, clinPaginationLabel, clinPaginationButtonsBox, 8, 1);
    }

    public static class SpecialiteItem {
        private final int idSpecialite;
        private final SimpleStringProperty nom, description, statut;

        public SpecialiteItem(String nom, String description, String statut) {
            this(0, nom, description, statut);
        }

        public SpecialiteItem(int idSpecialite, String nom, String description, String statut) {
            this.idSpecialite = idSpecialite;
            this.nom = new SimpleStringProperty(nom);
            this.description = new SimpleStringProperty(description);
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdSpecialite() { return idSpecialite; }

        public String getNom() { return nom.get(); }
        public void setNom(String v) { nom.set(v); }
        public String getDescription() { return description.get(); }
        public void setDescription(String v) { description.set(v); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String v) { statut.set(v); }

        public SimpleStringProperty nomProperty() { return nom; }
        public SimpleStringProperty descriptionProperty() { return description; }
        public SimpleStringProperty statutProperty() { return statut; }
    }

    public static class CliniqueRefItem {
        private final int idClinique;
        private final SimpleStringProperty nom, ville, commune, adresse, telephone, statut;

        public CliniqueRefItem(String nom, String ville, String commune, String adresse, String telephone, String statut) {
            this(0, nom, ville, commune, adresse, telephone, statut);
        }

        public CliniqueRefItem(int idClinique, String nom, String ville, String commune, String adresse, String telephone, String statut) {
            this.idClinique = idClinique;
            this.nom = new SimpleStringProperty(nom);
            this.ville = new SimpleStringProperty(ville);
            this.commune = new SimpleStringProperty(commune);
            this.adresse = new SimpleStringProperty(adresse);
            this.telephone = new SimpleStringProperty(telephone);
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdClinique() { return idClinique; }

        public String getNom() { return nom.get(); }
        public void setNom(String v) { nom.set(v); }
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

        public SimpleStringProperty nomProperty() { return nom; }
        public SimpleStringProperty villeProperty() { return ville; }
        public SimpleStringProperty communeProperty() { return commune; }
        public SimpleStringProperty adresseProperty() { return adresse; }
        public SimpleStringProperty telephoneProperty() { return telephone; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}