package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.MedecinDAO;
import com.bigfive.keneya.dao.MedecinDAO.ConsultationChoix;
import com.bigfive.keneya.dao.MedecinDAO.PatientChoix;
import com.bigfive.keneya.dao.MedecinDAO.ProfilMedecin;
import com.bigfive.keneya.util.SessionManager;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    @FXML private Label apercuMedecinLabel;
    @FXML private Label apercuSpecialiteLabel;
    @FXML private Label apercuSignatureLabel;
    @FXML private VBox apercuMedicamentsBox;
    @FXML private Label apercuRecoLabel;

    private final MedecinDAO medecinDAO = new MedecinDAO();
    private final List<LigneMedoc> lignes = new ArrayList<>();
    private final Map<String, Integer> membresIds = new LinkedHashMap<>();
    private final Map<String, Integer> consultationsIds = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        String nomMed = SessionManager.getNomComplet() != null ? SessionManager.getNomComplet() : "Médecin";
        String specClin = SessionManager.getSousTitreProfil() != null ? SessionManager.getSousTitreProfil() : "KENEYA";
        try {
            ProfilMedecin pm = medecinDAO.chargerProfilMedecin(SessionManager.getIdMedecin());
            if (pm != null) {
                nomMed = pm.nomComplet();
                specClin = pm.specialite() + " · " + pm.clinique();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        apercuMedecinLabel.setText(nomMed);
        apercuSpecialiteLabel.setText(specClin);
        apercuSignatureLabel.setText("Signé : " + nomMed);

        try {
            for (PatientChoix p : medecinDAO.listerTousLesMembresPourCombo()) {
                membresIds.put(p.nomComplet(), p.idMembre());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        patientCombo.setItems(FXCollections.observableArrayList(membresIds.keySet()));
        if (!patientCombo.getItems().isEmpty()) {
            patientCombo.setValue(patientCombo.getItems().get(0));
        }
        chargerConsultationsPatient();

        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        apercuDateLabel.setText("Émis le : " + dateStr);

        patientCombo.setOnAction(e -> {
            feedbackLabel.setText("");
            chargerConsultationsPatient();
            actualiserApercu();
        });
        consultationCombo.setOnAction(e -> { feedbackLabel.setText(""); actualiserApercu(); });
        recommandationsArea.textProperty().addListener((obs, o, n) -> { feedbackLabel.setText(""); actualiserApercu(); });

        ajouterLigne("", "", "", "");
        actualiserApercu();
    }

    private void chargerConsultationsPatient() {
        consultationsIds.clear();
        String patientNom = patientCombo.getValue();
        Integer idMembre = patientNom != null ? membresIds.get(patientNom) : null;
        if (idMembre != null && SessionManager.getIdMedecin() > 0) {
            try {
                for (ConsultationChoix c : medecinDAO.listerConsultationsPourOrdonnance(SessionManager.getIdMedecin(), idMembre)) {
                    consultationsIds.put(c.libelle(), c.idRdv());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (consultationsIds.isEmpty()) {
            consultationCombo.setItems(FXCollections.observableArrayList("Consultation du jour"));
            consultationCombo.setValue("Consultation du jour");
        } else {
            consultationCombo.setItems(FXCollections.observableArrayList(consultationsIds.keySet()));
            consultationCombo.setValue(consultationCombo.getItems().get(0));
        }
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
        String pat = patientCombo.getValue();
        String con = consultationCombo.getValue();
        apercuPatientLabel.setText(pat != null ? pat : "Aucun patient sélectionné");
        apercuConsultLabel.setText(con != null ? con : "—");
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

    private String construireTexteOrdonnance() {
        StringBuilder sb = new StringBuilder();
        for (LigneMedoc lm : lignes) {
            String med = lm.nom.getText().trim();
            if (!med.isEmpty()) {
                if (sb.length() > 0) sb.append(" ; ");
                sb.append(med);
                if (!lm.dosage.getText().trim().isEmpty()) sb.append(" (").append(lm.dosage.getText().trim()).append(")");
                if (!lm.poso.getText().trim().isEmpty()) sb.append(" : ").append(lm.poso.getText().trim());
                if (!lm.duree.getText().trim().isEmpty()) sb.append(" pendant ").append(lm.duree.getText().trim());
            }
        }
        String reco = recommandationsArea.getText() == null ? "" : recommandationsArea.getText().trim();
        if (!reco.isEmpty()) {
            sb.append(" | Recommandations : ").append(reco);
        }
        return sb.toString();
    }

    @FXML
    private void handleEnregistrerBrouillon() {
        persisterOrdonnance("✓ Brouillon enregistré pour " + patientCombo.getValue());
    }

    @FXML
    private void handleGenererOrdonnance() {
        persisterOrdonnance("✓ Ordonnance signée et enregistrée pour " + patientCombo.getValue());
    }

    private void persisterOrdonnance(String messageSucces) {
        String patientNom = patientCombo.getValue();
        Integer idMembre = patientNom != null ? membresIds.get(patientNom) : null;
        if (idMembre == null || SessionManager.getIdMedecin() <= 0) {
            feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
            feedbackLabel.setText("Veuillez sélectionner un patient.");
            return;
        }
        String texte = construireTexteOrdonnance();
        if (texte.isBlank()) {
            feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
            feedbackLabel.setText("Veuillez saisir au moins un médicament ou une recommandation.");
            return;
        }
        String lib = consultationCombo.getValue();
        Integer idRdv = lib != null ? consultationsIds.get(lib) : null;
        try {
            medecinDAO.sauvegarderOuCreerOrdonnance(SessionManager.getIdMedecin(), idMembre, idRdv, texte);
            chargerConsultationsPatient();
            feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
            feedbackLabel.setText(messageSucces);
        } catch (Exception e) {
            e.printStackTrace();
            feedbackLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;");
            feedbackLabel.setText("Erreur enregistrement ordonnance : " + e.getMessage());
        }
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