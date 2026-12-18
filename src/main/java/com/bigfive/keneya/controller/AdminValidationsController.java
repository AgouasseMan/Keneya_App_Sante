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
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.text.Normalizer;
import java.util.List;
import java.util.stream.Collectors;

public class AdminValidationsController {

    @FXML private Label kpiAttenteLabel;
    @FXML private Label kpiValidesLabel;
    @FXML private Label kpiRefusesLabel;

    @FXML private TextField searchValidationField;
    @FXML private Button tabToutes;
    @FXML private Button tabAttente;
    @FXML private Button tabValides;
    @FXML private Button tabRefuses;

    @FXML private TableView<DemandeMedecinItem> validationsTable;
    @FXML private TableColumn<DemandeMedecinItem, String> colNom;
    @FXML private TableColumn<DemandeMedecinItem, String> colOrdre;
    @FXML private TableColumn<DemandeMedecinItem, String> colSpecialite;
    @FXML private TableColumn<DemandeMedecinItem, String> colClinique;
    @FXML private TableColumn<DemandeMedecinItem, String> colDate;
    @FXML private TableColumn<DemandeMedecinItem, String> colStatut;
    @FXML private TableColumn<DemandeMedecinItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final AdminDAO adminDAO = new AdminDAO();
    private final ObservableList<DemandeMedecinItem> toutesLesDemandes = FXCollections.observableArrayList();
    private String filtreStatut = "TOUTES";

    @FXML
    public void initialize() {
        colNom.setCellValueFactory(d -> d.getValue().nomProperty());
        colOrdre.setCellValueFactory(d -> d.getValue().ordreProperty());
        colSpecialite.setCellValueFactory(d -> d.getValue().specialiteProperty());
        colClinique.setCellValueFactory(d -> d.getValue().cliniqueProperty());
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());

        colNom.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String nom, boolean empty) {
                super.updateItem(nom, empty);
                if (empty || nom == null) {
                    setText(null);
                    return;
                }
                setText(nom);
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
                if ("Validé".equalsIgnoreCase(statut)) badge.getStyleClass().add("badge-valide");
                else if ("Refusé".equalsIgnoreCase(statut)) badge.getStyleClass().add("badge-refuse");
                else badge.getStyleClass().add("badge-attente");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnDossier = new Button("Dossier");
            private final Button btnRefuser = new Button("Refuser");
            private final Button btnValider = new Button("Valider");

            {
                btnDossier.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #334155; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 9px; -fx-cursor: hand;");
                btnRefuser.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 9px; -fx-cursor: hand;");
                btnValider.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #15803D; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 5px; -fx-padding: 4px 9px; -fx-cursor: hand;");

                btnDossier.setOnAction(e -> ouvrirDossierValidation(getTableView().getItems().get(getIndex())));
                btnRefuser.setOnAction(e -> traiterDecision(getTableView().getItems().get(getIndex()), false));
                btnValider.setOnAction(e -> traiterDecision(getTableView().getItems().get(getIndex()), true));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    DemandeMedecinItem d = getTableView().getItems().get(getIndex());
                    boolean enAttente = "En attente".equalsIgnoreCase(d.getStatut());
                    btnRefuser.setVisible(enAttente);
                    btnRefuser.setManaged(enAttente);
                    btnValider.setVisible(enAttente);
                    btnValider.setManaged(enAttente);

                    HBox box = new HBox(6.0, btnDossier, btnValider, btnRefuser);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                }
            }
        });

        chargerDemandes();
        if (searchValidationField != null) {
            searchValidationField.textProperty().addListener((obs, ancienVal, nouveauVal) -> appliquerFiltre());
        }
        appliquerFiltre();
    }

    private void chargerDemandes() {
        try {
            toutesLesDemandes.setAll(adminDAO.listerDemandesMedecins());
        } catch (Exception e) {
            e.printStackTrace();
            toutesLesDemandes.clear();
        }
    }

    private void traiterDecision(DemandeMedecinItem d, boolean valider) {
        if (d == null) return;
        try {
            if (d.getIdMedecin() > 0) {
                adminDAO.validerOuRefuserMedecin(d.getIdMedecin(), valider);
            }
            chargerDemandes();
            appliquerFiltre();
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Erreur lors de la validation : " + e.getMessage(), ButtonType.OK);
            alert.showAndWait();
        }
    }

    @FXML private void filtrerToutes() { filtreStatut = "TOUTES"; activerOnglet(tabToutes); appliquerFiltre(); }
    @FXML private void filtrerAttente() { filtreStatut = "En attente"; activerOnglet(tabAttente); appliquerFiltre(); }
    @FXML private void filtrerValides() { filtreStatut = "Validé"; activerOnglet(tabValides); appliquerFiltre(); }
    @FXML private void filtrerRefuses() { filtreStatut = "Refusé"; activerOnglet(tabRefuses); appliquerFiltre(); }

    private void activerOnglet(Button actif) {
        for (Button b : List.of(tabToutes, tabAttente, tabValides, tabRefuses)) {
            b.getStyleClass().removeAll("onglet-role", "onglet-role-actif");
            b.getStyleClass().add(b == actif ? "onglet-role-actif" : "onglet-role");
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

    private void appliquerFiltre() {
        String recherche = (searchValidationField != null) ? normaliser(searchValidationField.getText()) : "";

        List<DemandeMedecinItem> filtres = toutesLesDemandes.stream()
                .filter(d -> "TOUTES".equals(filtreStatut) || normaliser(d.getStatut()).equals(normaliser(filtreStatut)))
                .filter(d -> recherche.isEmpty()
                        || normaliser(d.getNom()).contains(recherche)
                        || normaliser(d.getOrdre()).contains(recherche)
                        || normaliser(d.getSpecialite()).contains(recherche)
                        || normaliser(d.getClinique()).contains(recherche)
                        || normaliser(d.getDate()).contains(recherche)
                        || normaliser(d.getStatut()).contains(recherche)
                        || normaliser(d.email).contains(recherche)
                        || normaliser(d.telephone).contains(recherche))
                .collect(Collectors.toList());

        PaginationHelper.paginer(validationsTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);

        long attente = toutesLesDemandes.stream().filter(d -> "En attente".equalsIgnoreCase(d.getStatut())).count();
        long valides = toutesLesDemandes.stream().filter(d -> "Validé".equalsIgnoreCase(d.getStatut())).count();
        long refuses = toutesLesDemandes.stream().filter(d -> "Refusé".equalsIgnoreCase(d.getStatut())).count();

        kpiAttenteLabel.setText(attente + (attente > 1 ? " dossiers" : " dossier"));
        kpiValidesLabel.setText(valides + (valides > 1 ? " praticiens" : " praticien"));
        kpiRefusesLabel.setText(refuses + (refuses > 1 ? " dossiers" : " dossier"));
    }

    private void ouvrirDossierValidation(DemandeMedecinItem d) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (validationsTable.getScene() != null) {
            modal.initOwner(validationsTable.getScene().getWindow());
        }
        modal.setTitle("KENEYA — Dossier praticien : " + d.getNom());

        VBox box = new VBox(14.0);
        box.setPrefWidth(540.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        HBox head = new HBox();
        head.setAlignment(Pos.CENTER_LEFT);
        Label titre = new Label(d.getNom());
        titre.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label badge = new Label(d.getStatut());
        badge.getStyleClass().add("Validé".equalsIgnoreCase(d.getStatut()) ? "badge-valide"
                : ("Refusé".equalsIgnoreCase(d.getStatut()) ? "badge-refuse" : "badge-attente"));
        head.getChildren().addAll(titre, sp, badge);

        VBox details = new VBox(8.0);
        details.setPadding(new Insets(14.0));
        details.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        details.getChildren().addAll(
                new Label("Numéro d'ordre national : " + d.getOrdre()),
                new Label("Spécialité déclarée : " + d.getSpecialite()),
                new Label("Clinique de rattachement : " + d.getClinique()),
                new Label("Adresse e-mail : " + d.email),
                new Label("Téléphone : " + d.telephone),
                new Label("Statut actuel : " + d.getStatut())
        );

        List<AdminDAO.PatientSuiviResume> patientsSuivis = List.of();
        try {
            patientsSuivis = adminDAO.listerPatientsSuivisParMedecin(d.getIdMedecin());
        } catch (Exception ignored) {
        }
        VBox sectionPatients = AdminUtilisateursController.construireSectionPatients(
                "Patients suivis individuellement (" + patientsSuivis.size() + ")",
                "Aucun patient suivi individuellement pour ce praticien.",
                patientsSuivis
        );

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-secondaire");
        btnFermer.setOnAction(e -> modal.close());

        Button btnRef = new Button("Refuser le dossier");
        btnRef.getStyleClass().add("bouton-secondaire");
        btnRef.setStyle("-fx-text-fill: #DC2626;");
        btnRef.setOnAction(e -> {
            traiterDecision(d, false);
            modal.close();
        });

        Button btnVal = new Button("Valider et activer le compte");
        btnVal.getStyleClass().add("bouton-primaire");
        btnVal.setOnAction(e -> {
            traiterDecision(d, true);
            modal.close();
        });

        actions.getChildren().addAll(btnFermer, btnRef, btnVal);
        box.getChildren().addAll(head, details, sectionPatients, actions);

        Scene scene = new Scene(box);
        if (getClass().getResource("/css/style.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        }
        modal.setScene(scene);
        modal.setResizable(false);
        modal.show();
    }

    public static class DemandeMedecinItem {
        private final int idMedecin;
        private final SimpleStringProperty nom, ordre, specialite, clinique, date, statut;
        final String email, telephone;

        public DemandeMedecinItem(String nom, String ordre, String specialite, String clinique, String date, String statut, String email, String telephone) {
            this(0, nom, ordre, specialite, clinique, date, statut, email, telephone);
        }

        public DemandeMedecinItem(int idMedecin, String nom, String ordre, String specialite, String clinique, String date, String statut, String email, String telephone) {
            this.idMedecin = idMedecin;
            this.nom = new SimpleStringProperty(nom);
            this.ordre = new SimpleStringProperty(ordre);
            this.specialite = new SimpleStringProperty(specialite);
            this.clinique = new SimpleStringProperty(clinique);
            this.date = new SimpleStringProperty(date);
            this.statut = new SimpleStringProperty(statut);
            this.email = email;
            this.telephone = telephone;
        }

        public int getIdMedecin() { return idMedecin; }

        public String getNom() { return nom.get(); }
        public String getOrdre() { return ordre.get(); }
        public String getSpecialite() { return specialite.get(); }
        public String getClinique() { return clinique.get(); }
        public String getDate() { return date.get(); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { this.statut.set(s); }

        public SimpleStringProperty nomProperty() { return nom; }
        public SimpleStringProperty ordreProperty() { return ordre; }
        public SimpleStringProperty specialiteProperty() { return specialite; }
        public SimpleStringProperty cliniqueProperty() { return clinique; }
        public SimpleStringProperty dateProperty() { return date; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}