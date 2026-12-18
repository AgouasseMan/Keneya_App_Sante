package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.AdminDAO;
import com.bigfive.keneya.dao.AdminDAO.AdminDashboardKpis;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Map;

public class AdminDashboardController {

    private final AdminDAO adminDAO = new AdminDAO();

    @FXML private Label kpiFamillesVal;
    @FXML private Label kpiFamillesSub;
    @FXML private Label kpiMedecinsVal;
    @FXML private Label kpiMedecinsSub;
    @FXML private Label kpiConsultsVal;
    @FXML private Label kpiConsultsSub;

    @FXML private HBox barChartContainer;
    @FXML private VBox specialitesBarsContainer;

    @FXML private TableView<ActiviteRecenteItem> activitesTable;
    @FXML private TableColumn<ActiviteRecenteItem, String> colUtilisateur;
    @FXML private TableColumn<ActiviteRecenteItem, String> colRole;
    @FXML private TableColumn<ActiviteRecenteItem, String> colAction;
    @FXML private TableColumn<ActiviteRecenteItem, String> colDate;

    @FXML
    public void initialize() {
        chargerKpis();
        construireGraphiqueInscriptions();
        construireBarresSpecialites();
        initialiserTableActivites();
    }

    private void chargerKpis() {
        try {
            AdminDashboardKpis kpis = adminDAO.chargerDashboardKpis();
            kpiFamillesVal.setText(String.valueOf(kpis.nbFamilles()));
            kpiFamillesSub.setText(kpis.nbMembres() + (kpis.nbMembres() > 1 ? " membres enregistrés" : " membre enregistré"));
            kpiMedecinsVal.setText(String.valueOf(kpis.nbMedecinsValides()));
            kpiMedecinsSub.setText(kpis.nbMedecinsAttente() + (kpis.nbMedecinsAttente() > 1 ? " validations en attente" : " validation en attente"));
            kpiConsultsVal.setText(String.valueOf(kpis.nbConsultations()));
            kpiConsultsSub.setText(kpis.nbConsultationsTerminees() + (kpis.nbConsultationsTerminees() > 1 ? " consultations terminées" : " consultation terminée"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void construireGraphiqueInscriptions() {
        barChartContainer.getChildren().clear();

        String[] labels = {"Patients", "Médecins", "Admins"};
        int[] valeurs = {0, 0, 0};
        try {
            Map<String, Integer> roles = adminDAO.listerRepartitionRoles();
            valeurs[0] = roles.getOrDefault("PATIENT", 0);
            valeurs[1] = roles.getOrDefault("MEDECIN", 0);
            valeurs[2] = roles.getOrDefault("ADMIN", 0);
        } catch (Exception e) {
            e.printStackTrace();
        }

        double maxVal = Math.max(1.0, Math.max(valeurs[0], Math.max(valeurs[1], valeurs[2])));
        double maxHauteurPx = 165.0;

        for (int i = 0; i < labels.length; i++) {
            VBox colonne = new VBox(8.0);
            colonne.setAlignment(Pos.BOTTOM_CENTER);
            HBox.setHgrow(colonne, Priority.ALWAYS);

            Region barre = new Region();
            double h = Math.max(12.0, (valeurs[i] / maxVal) * maxHauteurPx);
            barre.setPrefWidth(40.0);
            barre.setMaxWidth(40.0);
            barre.setMinHeight(h);
            barre.setPrefHeight(h);
            barre.setStyle("-fx-background-color: #1E3A8A; -fx-background-radius: 3px 3px 0 0; -fx-cursor: hand;");

            Tooltip.install(barre, new Tooltip(labels[i] + " : " + valeurs[i] + " compte(s)"));

            Region ligneBase = new Region();
            ligneBase.setPrefHeight(1.0);
            ligneBase.setMaxWidth(Double.MAX_VALUE);
            ligneBase.setStyle("-fx-background-color: #E2E8F0;");

            Label lblMois = new Label(labels[i] + " (" + valeurs[i] + ")");
            lblMois.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

            colonne.getChildren().addAll(barre, ligneBase, lblMois);
            barChartContainer.getChildren().add(colonne);
        }
    }

    private void construireBarresSpecialites() {
        specialitesBarsContainer.getChildren().clear();

        Map<String, Integer> specs;
        try {
            specs = adminDAO.listerRepartitionSpecialites();
        } catch (Exception e) {
            e.printStackTrace();
            specs = Map.of();
        }

        int total = specs.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            specialitesBarsContainer.getChildren().add(new Label("Aucun médecin enregistré."));
            return;
        }

        for (Map.Entry<String, Integer> entry : specs.entrySet()) {
            int pct = (int) Math.round((entry.getValue() * 100.0) / total);
            VBox item = new VBox(5.0);

            HBox top = new HBox();
            Label lNom = new Label(entry.getKey());
            lNom.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155;");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label lPct = new Label(entry.getValue() + " (" + pct + "%)");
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
            double largeur = Math.max(24.0, (pct / 100.0) * 310.0);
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

        ObservableList<ActiviteRecenteItem> items = FXCollections.observableArrayList();
        try {
            List<ActiviteRecenteItem> recents = adminDAO.listerActivitesRecentes();
            items.addAll(recents);
        } catch (Exception e) {
            e.printStackTrace();
        }

        activitesTable.setItems(items);
        double h = 40.0 + (Math.max(1, items.size()) * 44.0);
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