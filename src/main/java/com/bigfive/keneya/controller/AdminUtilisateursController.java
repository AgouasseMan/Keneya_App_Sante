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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class AdminUtilisateursController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilterCombo;
    @FXML private ComboBox<String> statutFilterCombo;
    @FXML private Label feedbackLabel;

    @FXML private TableView<UtilisateurItem> utilisateursTable;
    @FXML private TableColumn<UtilisateurItem, String> colNom;
    @FXML private TableColumn<UtilisateurItem, String> colRole;
    @FXML private TableColumn<UtilisateurItem, String> colEmail;
    @FXML private TableColumn<UtilisateurItem, String> colActivite;
    @FXML private TableColumn<UtilisateurItem, String> colStatut;
    @FXML private TableColumn<UtilisateurItem, String> colActions;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final AdminDAO adminDAO = new AdminDAO();
    private final ObservableList<UtilisateurItem> tousLesUtilisateurs = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        roleFilterCombo.setItems(FXCollections.observableArrayList("Tous les rôles", "Famille", "Médecin", "Administrateur"));
        roleFilterCombo.setValue("Tous les rôles");

        statutFilterCombo.setItems(FXCollections.observableArrayList("Tous les statuts", "Actif", "Suspendu"));
        statutFilterCombo.setValue("Tous les statuts");

        colNom.setCellValueFactory(d -> d.getValue().nomProperty());
        colRole.setCellValueFactory(d -> d.getValue().roleProperty());
        colEmail.setCellValueFactory(d -> d.getValue().emailProperty());
        colActivite.setCellValueFactory(d -> d.getValue().activiteProperty());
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
                badge.getStyleClass().add("Actif".equalsIgnoreCase(statut) ? "badge-valide" : "badge-refuse");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnConsulter = new Button("Consulter");
            private final Button btnModifier = new Button("Modifier");
            private final Button btnToggle = new Button("Suspendre");
            private final Button btnSupprimer = new Button("Supprimer");

            {
                btnConsulter.setStyle("-fx-background-color: transparent; -fx-text-fill: #334155; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 3px 5px;");
                btnModifier.setStyle("-fx-background-color: transparent; -fx-text-fill: #2563EB; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 3px 5px;");
                btnSupprimer.setStyle("-fx-background-color: transparent; -fx-text-fill: #DC2626; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 3px 5px;");

                btnConsulter.setOnAction(e -> ouvrirFicheUtilisateur(getTableView().getItems().get(getIndex())));
                btnModifier.setOnAction(e -> ouvrirFormulaireUtilisateur(getTableView().getItems().get(getIndex())));
                btnToggle.setOnAction(e -> {
                    UtilisateurItem u = getTableView().getItems().get(getIndex());
                    boolean actif = "Actif".equalsIgnoreCase(u.getStatut());
                    try {
                        if (u.getIdUser() > 0) {
                            adminDAO.changerStatutUtilisateur(u.getIdUser(), !actif);
                        }
                        chargerUtilisateurs();
                        feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                        feedbackLabel.setText("✓ Statut mis à jour pour " + u.getNom());
                        appliquerFiltres();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                        feedbackLabel.setText("Erreur mise à jour statut : " + ex.getMessage());
                    }
                });
                btnSupprimer.setOnAction(e -> confirmerSuppression(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    UtilisateurItem u = getTableView().getItems().get(getIndex());
                    boolean actif = "Actif".equalsIgnoreCase(u.getStatut());
                    btnToggle.setText(actif ? "Suspendre" : "Réactiver");
                    btnToggle.setStyle(actif
                            ? "-fx-background-color: transparent; -fx-text-fill: #D97706; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 3px 5px;"
                            : "-fx-background-color: transparent; -fx-text-fill: #15803D; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 3px 5px;");

                    HBox box = new HBox(4.0, btnConsulter, btnModifier, btnToggle, btnSupprimer);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                }
            }
        });

        chargerUtilisateurs();

        searchField.textProperty().addListener((obs, o, n) -> appliquerFiltres());
        roleFilterCombo.setOnAction(e -> appliquerFiltres());
        statutFilterCombo.setOnAction(e -> appliquerFiltres());

        appliquerFiltres();
    }

    private void chargerUtilisateurs() {
        try {
            tousLesUtilisateurs.setAll(adminDAO.listerUtilisateurs());
        } catch (Exception e) {
            e.printStackTrace();
            tousLesUtilisateurs.clear();
            feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
            feedbackLabel.setText("Erreur chargement utilisateurs : " + e.getMessage());
        }
    }

    @FXML
    private void handleNouvelUtilisateur() {
        ouvrirFormulaireUtilisateur(null);
    }

    private void appliquerFiltres() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String role = roleFilterCombo.getValue();
        String statut = statutFilterCombo.getValue();

        List<UtilisateurItem> filtres = tousLesUtilisateurs.stream()
                .filter(u -> q.isEmpty() || u.getNom().toLowerCase().contains(q) || u.getEmail().toLowerCase().contains(q))
                .filter(u -> role == null || "Tous les rôles".equals(role) || u.getRole().equalsIgnoreCase(role))
                .filter(u -> statut == null || "Tous les statuts".equals(statut) || u.getStatut().equalsIgnoreCase(statut))
                .collect(Collectors.toList());

        PaginationHelper.paginer(utilisateursTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    private void ouvrirFicheUtilisateur(UtilisateurItem u) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (utilisateursTable.getScene() != null) {
            modal.initOwner(utilisateursTable.getScene().getWindow());
        }
        modal.setTitle("KENEYA — Fiche utilisateur : " + u.getNom());

        VBox box = new VBox(14.0);
        box.setPrefWidth(430.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        HBox top = new HBox();
        Label titre = new Label(u.getNom());
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label badge = new Label(u.getStatut());
        badge.getStyleClass().add("Actif".equalsIgnoreCase(u.getStatut()) ? "badge-valide" : "badge-refuse");
        top.getChildren().addAll(titre, sp, badge);

        VBox infos = new VBox(8.0);
        infos.setPadding(new Insets(14.0));
        infos.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        infos.getChildren().addAll(
                new Label("Rôle plateforme : " + u.getRole()),
                new Label("Adresse e-mail : " + u.getEmail()),
                new Label("Téléphone : " + u.getTelephone()),
                new Label("Dernière activité : " + u.getActivite())
        );

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnEditer = new Button("Modifier");
        btnEditer.getStyleClass().add("bouton-secondaire");
        btnEditer.setOnAction(e -> {
            modal.close();
            ouvrirFormulaireUtilisateur(u);
        });

        Button btnFermer = new Button("Fermer");
        btnFermer.getStyleClass().add("bouton-primaire");
        btnFermer.setOnAction(e -> modal.close());

        actions.getChildren().addAll(btnEditer, btnFermer);
        box.getChildren().addAll(top, infos, actions);

        afficherModal(modal, box);
    }

    private void ouvrirFormulaireUtilisateur(UtilisateurItem existant) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (utilisateursTable.getScene() != null) {
            modal.initOwner(utilisateursTable.getScene().getWindow());
        }
        modal.setTitle(existant == null ? "KENEYA — Nouvel utilisateur" : "KENEYA — Modifier l'utilisateur");

        VBox box = new VBox(12.0);
        box.setPrefWidth(440.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label(existant == null ? "Créer un compte utilisateur" : "Modifier le compte utilisateur");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        TextField tfNom = creerChamp(existant == null ? "" : existant.getNom(), "Nom complet");
        TextField tfEmail = creerChamp(existant == null ? "" : existant.getEmail(), "adresse@keneya.ci");
        TextField tfTel = creerChamp(existant == null ? "" : existant.getTelephone(), "+225 07 ...");

        ComboBox<String> cbRole = new ComboBox<>(FXCollections.observableArrayList("Famille", "Médecin", "Administrateur"));
        cbRole.setValue(existant == null ? "Administrateur" : existant.getRole());
        cbRole.setMaxWidth(Double.MAX_VALUE);
        cbRole.setPrefHeight(36.0);

        ComboBox<String> cbStatut = new ComboBox<>(FXCollections.observableArrayList("Actif", "Suspendu"));
        cbStatut.setValue(existant == null ? "Actif" : existant.getStatut());
        cbStatut.setMaxWidth(Double.MAX_VALUE);
        cbStatut.setPrefHeight(36.0);

        Label err = new Label();
        err.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px;");

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSave = new Button(existant == null ? "Créer le compte" : "Enregistrer");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            String n = tfNom.getText().trim();
            String m = tfEmail.getText().trim();
            if (n.isEmpty() || m.isEmpty()) {
                err.setText("Veuillez renseigner le nom et l'adresse e-mail.");
                return;
            }
            try {
                if (existant == null) {
                    adminDAO.creerUtilisateur(n, cbRole.getValue(), m, tfTel.getText().trim(), cbStatut.getValue());
                    feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                    feedbackLabel.setText("✓ Utilisateur « " + n + " » créé avec succès (mot de passe par défaut : Passer123!)");
                } else {
                    if (existant.getIdUser() > 0) {
                        adminDAO.modifierUtilisateur(existant.getIdUser(), n, cbRole.getValue(), m, tfTel.getText().trim(), cbStatut.getValue());
                    }
                    feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                    feedbackLabel.setText("✓ Compte de « " + n + " » mis à jour");
                }
                chargerUtilisateurs();
                appliquerFiltres();
                modal.close();
            } catch (Exception ex) {
                err.setText("Erreur SQL : " + ex.getMessage());
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSave);
        box.getChildren().addAll(
                titre,
                new Label("Nom et prénom"), tfNom,
                new Label("Rôle"), cbRole,
                new Label("Adresse e-mail"), tfEmail,
                new Label("Téléphone"), tfTel,
                new Label("Statut du compte"), cbStatut,
                err, actions
        );

        afficherModal(modal, box);
    }

    private void confirmerSuppression(UtilisateurItem u) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (utilisateursTable.getScene() != null) {
            modal.initOwner(utilisateursTable.getScene().getWindow());
        }
        modal.setTitle("KENEYA — Supprimer un utilisateur");

        VBox box = new VBox(14.0);
        box.setPrefWidth(410.0);
        box.setPadding(new Insets(24.0));
        box.setStyle("-fx-background-color: #FFFFFF;");

        Label titre = new Label("Confirmer la suppression");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        Label msg = new Label("Voulez-vous vraiment supprimer le compte de " + u.getNom() + " (" + u.getRole() + ") ? Cette action est irréversible.");
        msg.setWrapText(true);
        msg.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569;");

        HBox actions = new HBox(10.0);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button btnAnnuler = new Button("Annuler");
        btnAnnuler.getStyleClass().add("bouton-secondaire");
        btnAnnuler.setOnAction(e -> modal.close());

        Button btnSuppr = new Button("Supprimer définitivement");
        btnSuppr.setStyle("-fx-background-color: #DC2626; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 6px; -fx-padding: 8px 14px; -fx-cursor: hand;");
        btnSuppr.setOnAction(e -> {
            try {
                if (u.getIdUser() > 0) {
                    adminDAO.supprimerUtilisateur(u.getIdUser());
                }
                chargerUtilisateurs();
                feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedbackLabel.setText("✓ Compte de « " + u.getNom() + " » supprimé");
                appliquerFiltres();
                modal.close();
            } catch (Exception ex) {
                ex.printStackTrace();
                feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedbackLabel.setText("Erreur suppression : " + ex.getMessage());
                modal.close();
            }
        });

        actions.getChildren().addAll(btnAnnuler, btnSuppr);
        box.getChildren().addAll(titre, msg, actions);

        afficherModal(modal, box);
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

    private TextField creerChamp(String val, String prompt) {
        TextField tf = new TextField(val);
        tf.setPromptText(prompt);
        tf.setPrefHeight(36.0);
        tf.getStyleClass().add("champ-texte");
        return tf;
    }

    public static class UtilisateurItem {
        private final int idUser;
        private final SimpleStringProperty nom, role, email, telephone, activite, statut;

        public UtilisateurItem(String nom, String role, String email, String telephone, String activite, String statut) {
            this(0, nom, role, email, telephone, activite, statut);
        }

        public UtilisateurItem(int idUser, String nom, String role, String email, String telephone, String activite, String statut) {
            this.idUser = idUser;
            this.nom = new SimpleStringProperty(nom);
            this.role = new SimpleStringProperty(role);
            this.email = new SimpleStringProperty(email);
            this.telephone = new SimpleStringProperty(telephone);
            this.activite = new SimpleStringProperty(activite);
            this.statut = new SimpleStringProperty(statut);
        }

        public int getIdUser() { return idUser; }

        public String getNom() { return nom.get(); }
        public void setNom(String v) { nom.set(v); }
        public String getRole() { return role.get(); }
        public void setRole(String v) { role.set(v); }
        public String getEmail() { return email.get(); }
        public void setEmail(String v) { email.set(v); }
        public String getTelephone() { return telephone.get(); }
        public void setTelephone(String v) { telephone.set(v); }
        public String getActivite() { return activite.get(); }
        public String getStatut() { return statut.get(); }
        public void setStatut(String s) { this.statut.set(s); }

        public SimpleStringProperty nomProperty() { return nom; }
        public SimpleStringProperty roleProperty() { return role; }
        public SimpleStringProperty emailProperty() { return email; }
        public SimpleStringProperty activiteProperty() { return activite; }
        public SimpleStringProperty statutProperty() { return statut; }
    }
}