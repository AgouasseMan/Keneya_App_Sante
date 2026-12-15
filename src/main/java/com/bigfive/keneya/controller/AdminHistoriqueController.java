package com.bigfive.keneya.controller;

import com.bigfive.keneya.util.PaginationHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class AdminHistoriqueController {

    @FXML private TextField searchHistoriqueField;
    @FXML private DatePicker dateFilterPicker;
    @FXML private ComboBox<String> roleFilterCombo;
    @FXML private ComboBox<String> moduleFilterCombo;
    @FXML private Label exportFeedbackLabel;

    @FXML private TableView<JournalItem> journalTable;
    @FXML private TableColumn<JournalItem, String> colUtilisateur;
    @FXML private TableColumn<JournalItem, String> colRole;
    @FXML private TableColumn<JournalItem, String> colAction;
    @FXML private TableColumn<JournalItem, String> colModule;
    @FXML private TableColumn<JournalItem, String> colDate;
    @FXML private Label paginationInfoLabel;
    @FXML private HBox paginationButtonsBox;

    private final ObservableList<JournalItem> toutesLesEntrees = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        roleFilterCombo.setItems(FXCollections.observableArrayList(
                "Tous les rôles", "Administrateur", "Médecin", "Patient", "Système"
        ));
        roleFilterCombo.setValue("Tous les rôles");

        moduleFilterCombo.setItems(FXCollections.observableArrayList(
                "Tous les modules", "Validation médecins", "Consultations", "Facturation", "Sauvegardes"
        ));
        moduleFilterCombo.setValue("Tous les modules");

        colUtilisateur.setCellValueFactory(d -> d.getValue().utilisateurProperty());
        colRole.setCellValueFactory(d -> d.getValue().roleProperty());
        colAction.setCellValueFactory(d -> d.getValue().actionProperty());
        colModule.setCellValueFactory(d -> d.getValue().moduleProperty());
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());

        toutesLesEntrees.addAll(
                new JournalItem("Aminata Diarra", "Administrateur", "Validation du médecin Dr. Koffi", "Validation médecins", "24/06/2024 · 09h20"),
                new JournalItem("Dr. Yao Kouassi", "Médecin", "Clôture de la consultation Aya Koné", "Consultations", "24/06/2024 · 09h12"),
                new JournalItem("Jean Koné", "Patient", "Paiement facture FAC-2024-0618", "Facturation", "24/06/2024 · 08h54"),
                new JournalItem("Système", "Système", "Sauvegarde automatique terminée", "Sauvegardes", "24/06/2024 · 02h00")
        );

        if (searchHistoriqueField != null) {
            searchHistoriqueField.textProperty().addListener((obs, oldVal, newVal) -> appliquerFiltres());
        }
        dateFilterPicker.valueProperty().addListener((obs, o, n) -> appliquerFiltres());
        roleFilterCombo.setOnAction(e -> appliquerFiltres());
        moduleFilterCombo.setOnAction(e -> appliquerFiltres());

        appliquerFiltres();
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
        exportFeedbackLabel.setText("");
        String recherche = (searchHistoriqueField != null) ? normaliser(searchHistoriqueField.getText()) : "";
        String role = roleFilterCombo.getValue();
        String module = moduleFilterCombo.getValue();
        String dateFiltre = (dateFilterPicker.getValue() != null)
                ? dateFilterPicker.getValue().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                : "";

        List<JournalItem> filtres = toutesLesEntrees.stream()
                .filter(j -> dateFiltre.isEmpty() || j.getDate().startsWith(dateFiltre))
                .filter(j -> role == null || "Tous les rôles".equals(role) || normaliser(j.getRole()).equals(normaliser(role)))
                .filter(j -> module == null || "Tous les modules".equals(module) || normaliser(j.getModule()).equals(normaliser(module)))
                .filter(j -> recherche.isEmpty()
                        || normaliser(j.getUtilisateur()).contains(recherche)
                        || normaliser(j.getRole()).contains(recherche)
                        || normaliser(j.getAction()).contains(recherche)
                        || normaliser(j.getModule()).contains(recherche)
                        || normaliser(j.getDate()).contains(recherche))
                .collect(Collectors.toList());

        PaginationHelper.paginer(journalTable, filtres, paginationInfoLabel, paginationButtonsBox, 8, 1);
    }

    @FXML
    private void handleExporterJournal() {
        int nb = journalTable.getItems().size();
        exportFeedbackLabel.setText("✓ Export CSV généré (" + nb + " entrées)");
    }

    public static class JournalItem {
        private final SimpleStringProperty utilisateur, role, action, module, date;

        public JournalItem(String utilisateur, String role, String action, String module, String date) {
            this.utilisateur = new SimpleStringProperty(utilisateur);
            this.role = new SimpleStringProperty(role);
            this.action = new SimpleStringProperty(action);
            this.module = new SimpleStringProperty(module);
            this.date = new SimpleStringProperty(date);
        }

        public String getUtilisateur() { return utilisateur.get(); }
        public String getRole() { return role.get(); }
        public String getAction() { return action.get(); }
        public String getModule() { return module.get(); }
        public String getDate() { return date.get(); }

        public SimpleStringProperty utilisateurProperty() { return utilisateur; }
        public SimpleStringProperty roleProperty() { return role; }
        public SimpleStringProperty actionProperty() { return action; }
        public SimpleStringProperty moduleProperty() { return module; }
        public SimpleStringProperty dateProperty() { return date; }
    }
}