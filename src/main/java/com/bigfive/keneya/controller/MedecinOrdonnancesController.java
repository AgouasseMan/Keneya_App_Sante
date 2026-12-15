package com.bigfive.keneya.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MedecinOrdonnancesController {

    @FXML private ComboBox<String> patientCombo;
    @FXML private ComboBox<String> consultationCombo;
    @FXML private VBox medicamentsContainer;
    @FXML private TextArea recommandationsArea;
    @FXML private Label feedbackLabel;

    @FXML private VBox feuilleOrdonnance;
    @FXML private Label apercuDateLabel;
    @FXML private Label apercuPatientLabel;
    @FXML private Label apercuConsultLabel;
    @FXML private VBox apercuMedicamentsBox;
    @FXML private Label apercuRecoLabel;

    private final List<LigneMedoc> lignes = new ArrayList<>();

    @FXML
    public void initialize() {
        patientCombo.setItems(FXCollections.observableArrayList(
                "Aya Koné", "Kévin Bamba", "Léa Yapi", "Jean Koné", "Mariam Koné"
        ));
        patientCombo.setValue("Aya Koné");

        consultationCombo.setItems(FXCollections.observableArrayList(
                "15/12/2026 · Fièvre et toux",
                "15/12/2026 · Consultation de suivi",
                "15/12/2026 · Rappel vaccinal"
        ));
        consultationCombo.setValue("15/12/2026 · Fièvre et toux");

        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        apercuDateLabel.setText("Émis le : " + dateStr);

        recommandationsArea.setText("Bonne hydratation et surveillance de la température. Rappel vaccin ROR à planifier.");

        patientCombo.setOnAction(e -> { feedbackLabel.setText(""); actualiserApercu(); });
        consultationCombo.setOnAction(e -> { feedbackLabel.setText(""); actualiserApercu(); });
        recommandationsArea.textProperty().addListener((obs, o, n) -> { feedbackLabel.setText(""); actualiserApercu(); });

        ajouterLigne("Paracétamol pédiatrique", "15 mg/kg", "1 dose toutes les 6h", "5 jours");
        ajouterLigne("Sérum physiologique", "Dosette", "Lavage nasal 3x / jour", "5 jours");
        actualiserApercu();
    }

    @FXML
    private void handleAjouterMedicament() {
        feedbackLabel.setText("");
        ajouterLigne("", "", "", "");
        actualiserApercu();
    }

    private void ajouterLigne(String nom, String dosage, String posologie, String duree) {
        HBox row = new HBox(8.0);
        row.setAlignment(Pos.CENTER_LEFT);

        TextField tfNom = creerChamp("Médicament", nom);
        HBox.setHgrow(tfNom, Priority.ALWAYS);

        TextField tfDosage = creerChamp("Dosage", dosage);
        tfDosage.setPrefWidth(95);

        TextField tfPoso = creerChamp("Posologie", posologie);
        tfPoso.setPrefWidth(145);

        TextField tfDuree = creerChamp("Durée", duree);
        tfDuree.setPrefWidth(80);

        Button btnDel = new Button("×");
        btnDel.setStyle("-fx-background-color: transparent; -fx-text-fill: #94A3B8; -fx-font-size: 16px; -fx-cursor: hand; -fx-padding: 2px 6px;");

        LigneMedoc lm = new LigneMedoc(row, tfNom, tfDosage, tfPoso, tfDuree);
        lignes.add(lm);

        btnDel.setOnAction(e -> {
            if (lignes.size() > 1) {
                lignes.remove(lm);
                medicamentsContainer.getChildren().remove(row);
                actualiserApercu();
            }
        });

        row.getChildren().addAll(tfNom, tfDosage, tfPoso, tfDuree, btnDel);
        medicamentsContainer.getChildren().add(row);
    }

    private TextField creerChamp(String prompt, String val) {
        TextField tf = new TextField(val);
        tf.setPromptText(prompt);
        tf.setPrefHeight(35.0);
        tf.getStyleClass().add("champ-texte");
        tf.textProperty().addListener((obs, o, n) -> {
            feedbackLabel.setText("");
            actualiserApercu();
        });
        return tf;
    }

    private void actualiserApercu() {
        apercuPatientLabel.setText(patientCombo.getValue());
        apercuConsultLabel.setText(consultationCombo.getValue());
        apercuMedicamentsBox.getChildren().clear();

        int count = 0;
        for (LigneMedoc lm : lignes) {
            String med = lm.nom.getText().trim();
            if (!med.isEmpty()) {
                count++;
                String dosage = lm.dosage.getText().trim();
                String poso = lm.poso.getText().trim();
                String duree = lm.duree.getText().trim();

                StringBuilder sb = new StringBuilder("• ").append(med);
                if (!dosage.isEmpty()) sb.append(" (").append(dosage).append(")");
                if (!poso.isEmpty()) sb.append(" : ").append(poso);
                if (!duree.isEmpty()) sb.append(" pendant ").append(duree);
                sb.append(".");

                Label lbl = new Label(sb.toString());
                lbl.setWrapText(true);
                lbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #1E293B;");
                apercuMedicamentsBox.getChildren().add(lbl);
            }
        }

        if (count == 0) {
            Label vide = new Label("Ajoutez un médicament pour afficher son aperçu...");
            vide.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8; -fx-font-style: italic;");
            apercuMedicamentsBox.getChildren().add(vide);
        }

        String reco = recommandationsArea.getText() == null ? "" : recommandationsArea.getText().trim();
        apercuRecoLabel.setText(reco.isEmpty() ? "" : "Recommandations : " + reco);
    }

    @FXML
    private void handleEnregistrerBrouillon() {
        feedbackLabel.setText("✓ Brouillon enregistré pour " + patientCombo.getValue());
    }

    @FXML
    private void handleGenererOrdonnance() {
        feedbackLabel.setText("✓ Ordonnance signée et envoyée dans le dossier de " + patientCombo.getValue());
    }

    @FXML
    private void handleImprimerOrdonnance() {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(feuilleOrdonnance.getScene().getWindow())) {
            if (job.printPage(feuilleOrdonnance)) {
                job.endJob();
            }
        }
    }

    private static class LigneMedoc {
        final HBox row;
        final TextField nom, dosage, poso, duree;

        LigneMedoc(HBox row, TextField nom, TextField dosage, TextField poso, TextField duree) {
            this.row = row;
            this.nom = nom;
            this.dosage = dosage;
            this.poso = poso;
            this.duree = duree;
        }
    }
}