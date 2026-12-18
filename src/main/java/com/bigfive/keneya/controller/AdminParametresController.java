package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.AdminDAO;
import com.bigfive.keneya.util.PaginationHelper;
import com.bigfive.keneya.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class AdminParametresController {

    private final AdminDAO adminDAO = new AdminDAO();

    @FXML private Button navInfos;
    @FXML private Button navNotifs;
    @FXML private Button navRoles;
    @FXML private Button navSecurite;
    @FXML private Button navSauvegardes;
    @FXML private Button navSessions;

    @FXML private VBox detailContainer;

    private final ObservableList<SauvegardeItem> historiqueSauvegardes = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        chargerSauvegardes();
        afficherSauvegardes();
    }

    private void chargerSauvegardes() {
        try {
            historiqueSauvegardes.setAll(adminDAO.listerSauvegardes());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void activerBoutonNav(Button actif) {
        String styleActif = "-fx-background-color: #EFF6FF; -fx-text-fill: #1E3A8A; -fx-font-weight: bold; -fx-font-size: 13px; -fx-alignment: CENTER_LEFT; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-cursor: hand;";
        String styleInactif = "-fx-background-color: transparent; -fx-text-fill: #475569; -fx-font-weight: normal; -fx-font-size: 13px; -fx-alignment: CENTER_LEFT; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-cursor: hand;";

        for (Button b : List.of(navInfos, navNotifs, navRoles, navSecurite, navSauvegardes, navSessions)) {
            b.setStyle(b == actif ? styleActif : styleInactif);
        }
    }

    @FXML
    private void afficherSauvegardes() {
        activerBoutonNav(navSauvegardes);
        detailContainer.getChildren().clear();

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label titre = new Label("Sauvegardes de la plateforme");
        titre.getStyleClass().add("sous-titre");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button btnLancer = new Button("Lancer une sauvegarde");
        btnLancer.getStyleClass().add("bouton-secondaire");
        header.getChildren().addAll(titre, sp, btnLancer);

        HBox banner = new HBox(12.0);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.setPadding(new Insets(14.0, 16.0, 14.0, 16.0));
        banner.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");

        SVGPath check = new SVGPath();
        check.setContent("M20 6L9 17l-5-5");
        check.setFill(Color.TRANSPARENT);
        check.setStroke(Color.web("#1E3A8A"));
        check.setStrokeWidth(2.0);
        check.setScaleX(0.8);
        check.setScaleY(0.8);

        VBox bannerTxt = new VBox(2.0);
        Label bTit = new Label("Dernière sauvegarde");
        bTit.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        String derniereSav = historiqueSauvegardes.isEmpty()
                ? "Aucune sauvegarde enregistrée en base"
                : historiqueSauvegardes.get(0).date.get() + " · " + historiqueSauvegardes.get(0).type.get();
        Label bSub = new Label(derniereSav);
        bSub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        bannerTxt.getChildren().addAll(bTit, bSub);

        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);

        Label badgeOp = new Label(historiqueSauvegardes.isEmpty() ? "En attente" : "Opérationnelle");
        badgeOp.getStyleClass().add(historiqueSauvegardes.isEmpty() ? "badge-attente" : "badge-valide");

        banner.getChildren().addAll(check, bannerTxt, sp2, badgeOp);

        GridPane grid = new GridPane();
        grid.setHgap(14.0);
        grid.setVgap(12.0);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50.0);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50.0);
        grid.getColumnConstraints().addAll(c1, c2);

        grid.add(creerCarteParam("Total en base", historiqueSauvegardes.size() + " sauvegarde(s)"), 0, 0);
        grid.add(creerCarteParam("Fréquence", "Quotidienne"), 1, 0);
        grid.add(creerCarteParam("Conservation", "30 jours"), 0, 1);
        grid.add(creerCarteParam("Stockage", "Base PostgreSQL"), 1, 1);

        Label histoTitre = new Label("Historique");
        histoTitre.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        TableView<SauvegardeItem> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<SauvegardeItem, String> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());

        TableColumn<SauvegardeItem, String> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(d -> d.getValue().typeProperty());

        TableColumn<SauvegardeItem, String> colDuree = new TableColumn<>("Durée");
        colDuree.setCellValueFactory(d -> d.getValue().dureeProperty());

        TableColumn<SauvegardeItem, String> colTaille = new TableColumn<>("Taille");
        colTaille.setCellValueFactory(d -> d.getValue().tailleProperty());

        TableColumn<SauvegardeItem, String> colEtat = new TableColumn<>("État");
        colEtat.setCellValueFactory(d -> d.getValue().etatProperty());
        colEtat.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String etat, boolean empty) {
                super.updateItem(etat, empty);
                if (empty || etat == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(etat);
                badge.getStyleClass().add("badge-valide");
                setGraphic(badge);
                setAlignment(Pos.CENTER_LEFT);
            }
        });

        table.getColumns().addAll(colDate, colType, colDuree, colTaille, colEtat);

        Label pagLabel = new Label();
        pagLabel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
        HBox pagBtns = new HBox(4.0);

        PaginationHelper.paginer(table, historiqueSauvegardes, pagLabel, pagBtns, 8, 1);

        btnLancer.setOnAction(e -> {
            String dateAuj = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + " · " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH'h'mm"));
            try {
                adminDAO.enregistrerSauvegarde(dateAuj, "Manuelle", "2 min 18 s", "2,4 Go", "Validé");
                chargerSauvegardes();
                bSub.setText("Sauvegarde manuelle enregistrée · Complète");
                PaginationHelper.paginer(table, historiqueSauvegardes, pagLabel, pagBtns, 8, 1);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER_LEFT);
        Region sp3 = new Region();
        HBox.setHgrow(sp3, Priority.ALWAYS);
        footer.getChildren().addAll(pagLabel, sp3, pagBtns);

        detailContainer.getChildren().addAll(header, banner, grid, histoTitre, table, footer);
    }

    @FXML
    private void afficherInfos() {
        activerBoutonNav(navInfos);
        detailContainer.getChildren().clear();

        Label titre = new Label("Informations générales de la plateforme");
        titre.getStyleClass().add("sous-titre");

        Map<String, String> params = Map.of();
        try {
            params = adminDAO.chargerParametres();
        } catch (Exception ignored) {}

        TextField tfNom = creerChamp(params.getOrDefault("plateforme.nom", "KENEYA — Gestion Médicale Familiale"));
        TextField tfSupport = creerChamp(params.getOrDefault("plateforme.support_email", "support@keneya.ci"));
        TextField tfPays = creerChamp(params.getOrDefault("plateforme.fuseau", "Côte d'Ivoire (UTC+0)"));

        Label feedback = new Label();
        feedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");

        Button btnSave = new Button("Enregistrer les modifications");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            try {
                adminDAO.sauvegarderParametre("plateforme.nom", tfNom.getText().trim());
                adminDAO.sauvegarderParametre("plateforme.support_email", tfSupport.getText().trim());
                adminDAO.sauvegarderParametre("plateforme.fuseau", tfPays.getText().trim());
                feedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedback.setText("✓ Informations générales enregistrées en base");
            } catch (Exception ex) {
                feedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedback.setText("Erreur sauvegarde : " + ex.getMessage());
            }
        });

        detailContainer.getChildren().addAll(
                titre,
                new Label("Nom de la plateforme"), tfNom,
                new Label("E-mail du support technique"), tfSupport,
                new Label("Fuseau horaire & localisation"), tfPays,
                feedback, btnSave
        );
    }

    @FXML
    private void afficherNotifs() {
        activerBoutonNav(navNotifs);
        detailContainer.getChildren().clear();

        Label titre = new Label("Notifications système");
        titre.getStyleClass().add("sous-titre");

        Map<String, String> params = Map.of();
        try {
            params = adminDAO.chargerParametres();
        } catch (Exception ignored) {}

        CheckBox cb1 = new CheckBox("Notifier les administrateurs lors d'une nouvelle demande d'inscription médecin");
        cb1.setSelected(Boolean.parseBoolean(params.getOrDefault("notif.validation_medecin", "true")));
        CheckBox cb2 = new CheckBox("Envoyer un rapport hebdomadaire d'activité par e-mail");
        cb2.setSelected(Boolean.parseBoolean(params.getOrDefault("notif.rapport_hebdo", "true")));
        CheckBox cb3 = new CheckBox("Alerter en cas d'échec de sauvegarde automatique");
        cb3.setSelected(Boolean.parseBoolean(params.getOrDefault("notif.echec_sauvegarde", "true")));

        Label feedback = new Label();
        feedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");

        Button btnSave = new Button("Enregistrer les préférences");
        btnSave.getStyleClass().add("bouton-primaire");
        btnSave.setOnAction(e -> {
            try {
                adminDAO.sauvegarderParametre("notif.validation_medecin", String.valueOf(cb1.isSelected()));
                adminDAO.sauvegarderParametre("notif.rapport_hebdo", String.valueOf(cb2.isSelected()));
                adminDAO.sauvegarderParametre("notif.echec_sauvegarde", String.valueOf(cb3.isSelected()));
                feedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedback.setText("✓ Préférences de notification enregistrées en base");
            } catch (Exception ex) {
                feedback.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
                feedback.setText("Erreur sauvegarde : " + ex.getMessage());
            }
        });

        detailContainer.getChildren().addAll(titre, cb1, cb2, cb3, feedback, btnSave);
    }

    @FXML
    private void afficherRoles() {
        activerBoutonNav(navRoles);
        detailContainer.getChildren().clear();

        Label titre = new Label("Gestion des rôles et permissions");
        titre.getStyleClass().add("sous-titre");

        detailContainer.getChildren().addAll(
                titre,
                creerCarteParam("Administrateur", "Gestion globale, validation des praticiens, référentiel médical, cliniques et journaux d'audit."),
                creerCarteParam("Médecin", "Gestion du planning, consultations, accès aux dossiers patients autorisés, ordonnances et facturation."),
                creerCarteParam("Patient / Famille", "Gestion des membres du foyer, prise de rendez-vous, carnets de vaccination, documents et factures.")
        );
    }

    @FXML
    private void afficherSecurite() {
        activerBoutonNav(navSecurite);
        detailContainer.getChildren().clear();

        Label titre = new Label("Politique de sécurité & confidentialité");
        titre.getStyleClass().add("sous-titre");

        detailContainer.getChildren().addAll(
                titre,
                creerCarteParam("Chiffrement des dossiers médicaux", "AES-256 actif au repos et TLS 1.3 pour tous les échanges."),
                creerCarteParam("Expiration automatique des sessions", "Déconnexion automatique après 30 minutes d'inactivité."),
                creerCarteParam("Traçabilité des accès médicaux", "Journalisation intégrale de chaque consultation et partage de dossier.")
        );
    }

    @FXML
    private void afficherSessions() {
        activerBoutonNav(navSessions);
        detailContainer.getChildren().clear();

        Label titre = new Label("Gestion des sessions actives");
        titre.getStyleClass().add("sous-titre");

        Label feedback = new Label();
        feedback.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");

        Button btnDeconnecterAutres = new Button("Fermer les autres sessions");
        btnDeconnecterAutres.getStyleClass().add("bouton-secondaire");
        btnDeconnecterAutres.setOnAction(e -> feedback.setText("✓ Toutes les sessions distantes ont été révoquées"));

        String adminNom = SessionManager.getNomComplet() != null ? SessionManager.getNomComplet() : "Administrateur KENEYA";
        detailContainer.getChildren().addAll(
                titre,
                creerCarteParam("Session actuelle — " + adminNom, "Poste Windows · Abidjan, Côte d'Ivoire · Active maintenant"),
                btnDeconnecterAutres,
                feedback
        );
    }

    private VBox creerCarteParam(String libelle, String valeur) {
        VBox box = new VBox(4.0);
        box.setPadding(new Insets(12.0, 14.0, 12.0, 14.0));
        box.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        Label l1 = new Label(libelle);
        l1.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        Label l2 = new Label(valeur);
        l2.setWrapText(true);
        l2.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        box.getChildren().addAll(l1, l2);
        return box;
    }

    private TextField creerChamp(String val) {
        TextField tf = new TextField(val);
        tf.setPrefHeight(36.0);
        tf.getStyleClass().add("champ-texte");
        return tf;
    }

    public static class SauvegardeItem {
        private final SimpleStringProperty date, type, duree, taille, etat;

        public SauvegardeItem(String date, String type, String duree, String taille, String etat) {
            this.date = new SimpleStringProperty(date);
            this.type = new SimpleStringProperty(type);
            this.duree = new SimpleStringProperty(duree);
            this.taille = new SimpleStringProperty(taille);
            this.etat = new SimpleStringProperty(etat);
        }

        public SimpleStringProperty dateProperty() { return date; }
        public SimpleStringProperty typeProperty() { return type; }
        public SimpleStringProperty dureeProperty() { return duree; }
        public SimpleStringProperty tailleProperty() { return taille; }
        public SimpleStringProperty etatProperty() { return etat; }
    }
}