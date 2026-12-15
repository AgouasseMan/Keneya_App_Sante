package com.bigfive.keneya.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class AdminDashboardController {

    @FXML private HBox barChartContainer;
    @FXML private VBox specialitesBarsContainer;

    @FXML private TableView<ActiviteRecenteItem> activitesTable;
    @FXML private TableColumn<ActiviteRecenteItem, String> colUtilisateur;
    @FXML private TableColumn<ActiviteRecenteItem, String> colRole;
    @FXML private TableColumn<ActiviteRecenteItem, String> colAction;
    @FXML private TableColumn<ActiviteRecenteItem, String> colDate;

    @FXML
    public void initialize() {
        construireGraphiqueInscriptions();
        construireBarresSpecialites();
        initialiserTableActivites();
    }

    private void construireGraphiqueInscriptions() {
        String[] mois = {"Jan", "Fév", "Mar", "Avr", "Mai", "Juin"};
        int[] valeurs = {120, 165, 145, 210, 240, 275};
        double maxVal = 290.0;
        double maxHauteurPx = 165.0;

        barChartContainer.getChildren().clear();

        for (int i = 0; i < mois.length; i++) {
            VBox colonne = new VBox(8.0);
            colonne.setAlignment(Pos.BOTTOM_CENTER);
            HBox.setHgrow(colonne, Priority.ALWAYS);

            Region barre = new Region();
            double h = (valeurs[i] / maxVal) * maxHauteurPx;
            barre.setPrefWidth(32.0);
            barre.setMaxWidth(32.0);
            barre.setMinHeight(h);
            barre.setPrefHeight(h);
            barre.setStyle("-fx-background-color: #1E3A8A; -fx-background-radius: 3px 3px 0 0; -fx-cursor: hand;");

            Tooltip.install(barre, new Tooltip(mois[i] + " : +" + valeurs[i] + " inscriptions"));

            Region ligneBase = new Region();
            ligneBase.setPrefHeight(1.0);
            ligneBase.setMaxWidth(Double.MAX_VALUE);
            ligneBase.setStyle("-fx-background-color: #E2E8F0;");

            Label lblMois = new Label(mois[i]);
            lblMois.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

            colonne.getChildren().addAll(barre, ligneBase, lblMois);
            barChartContainer.getChildren().add(colonne);
        }
    }

    private void construireBarresSpecialites() {
        String[] noms = {"Médecine générale", "Pédiatrie", "Gynécologie", "Cardiologie", "Autres"};
        int[] pcts = {28, 19, 15, 12, 26};

        specialitesBarsContainer.getChildren().clear();

        for (int i = 0; i < noms.length; i++) {
            VBox item = new VBox(5.0);

            HBox top = new HBox();
            Label lNom = new Label(noms[i]);
            lNom.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155;");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label lPct = new Label(pcts[i] + "%");
            lPct.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
            top.getChildren().addAll(lNom, sp, lPct);

            StackPane track = new StackPane();
            track.setAlignment(Pos.CENTER_LEFT);
            track.setPrefHeight(7.0);
            track.setMaxHeight(7.0);
            track.setStyle("-fx-background-color: #E2E8F0; -fx-background-radius: 4px;");

            Region fill = new Region();
            fill.setPrefHeight(7.0);
            fill.setMaxHeight(7.0);
            double largeur = Math.max(24.0, (pcts[i] / 100.0) * 310.0);
            fill.setMaxWidth(largeur);
            fill.setPrefWidth(largeur);
            fill.setStyle("-fx-background-color: #1E3A8A; -fx-background-radius: 4px;");

            track.getChildren().add(fill);
            item.getChildren().addAll(top, track);
            specialitesBarsContainer.getChildren().add(item);
        }
    }

    private void initialiserTableActivites() {
        colUtilisateur.setCellValueFactory(d -> d.getValue().utilisateurProperty());
        colRole.setCellValueFactory(d -> d.getValue().roleProperty());
        colAction.setCellValueFactory(d -> d.getValue().actionProperty());
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());

        ObservableList<ActiviteRecenteItem> items = FXCollections.observableArrayList(
                new ActiviteRecenteItem("Aminata Diarra", "Administrateur", "Validation du médecin Dr. Koffi", "24/06/2024 · 09h20"),
                new ActiviteRecenteItem("Dr. Yao Kouassi", "Médecin", "Clôture de la consultation Aya Koné", "24/06/2024 · 09h12"),
                new ActiviteRecenteItem("Jean Koné", "Patient", "Paiement facture FAC-2024-0618", "24/06/2024 · 08h54")
        );

        activitesTable.setItems(items);
        double h = 40.0 + (items.size() * 44.0);
        activitesTable.setPrefHeight(h);
        activitesTable.setMinHeight(h);
        activitesTable.setMaxHeight(h);
    }

    @FXML
    private void handleVoirHistorique() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().chargerVue("/fxml/admin_historique.fxml", "Historique", 5);
        }
    }

    public static class ActiviteRecenteItem {
        private final SimpleStringProperty utilisateur, role, action, date;

        public ActiviteRecenteItem(String utilisateur, String role, String action, String date) {
            this.utilisateur = new SimpleStringProperty(utilisateur);
            this.role = new SimpleStringProperty(role);
            this.action = new SimpleStringProperty(action);
            this.date = new SimpleStringProperty(date);
        }

        public SimpleStringProperty utilisateurProperty() { return utilisateur; }
        public SimpleStringProperty roleProperty() { return role; }
        public SimpleStringProperty actionProperty() { return action; }
        public SimpleStringProperty dateProperty() { return date; }
    }
}