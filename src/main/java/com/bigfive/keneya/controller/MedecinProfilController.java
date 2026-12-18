package com.bigfive.keneya.controller;

import com.bigfive.keneya.dao.MedecinDAO;
import com.bigfive.keneya.dao.MedecinDAO.ProfilMedecin;
import com.bigfive.keneya.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class MedecinProfilController {

    private final MedecinDAO medecinDAO = new MedecinDAO();

    @FXML private Label bandeauCliniqueLabel;
    @FXML private Label avatarInitialesLabel;
    @FXML private Label titreNomLabel;
    @FXML private Label sousTitreSpecLabel;
    @FXML private Label feedbackLabel;

    @FXML private TextField nomField;
    @FXML private TextField ordreField;
    @FXML private TextField specialiteField;
    @FXML private TextField cliniqueField;
    @FXML private TextField emailField;
    @FXML private TextField telephoneField;

    @FXML
    public void initialize() {
        try {
            ProfilMedecin pm = medecinDAO.chargerProfilMedecin(SessionManager.getIdMedecin());
            if (pm != null) {
                bandeauCliniqueLabel.setText(pm.clinique() + " — " + pm.specialite());
                titreNomLabel.setText(pm.nomComplet());
                sousTitreSpecLabel.setText(pm.specialite() + " · Compte vérifié");
                nomField.setText(pm.nomComplet());
                ordreField.setText(pm.numeroOrdre());
                specialiteField.setText(pm.specialite());
                cliniqueField.setText(pm.clinique());
                emailField.setText(pm.email());
                telephoneField.setText(pm.telephone());
                mettreAJourInitiales(pm.nomComplet());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void mettreAJourInitiales(String nom) {
        String clean = nom == null ? "" : nom.replace("Dr.", "").trim();
        String[] parts = clean.split("\\s+");
        String init = parts.length >= 2
                ? ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase()
                : clean.substring(0, Math.min(2, clean.length())).toUpperCase();
        avatarInitialesLabel.setText(init);
    }

    @FXML
    private void handleEnregistrerProfil() {
        String nom = nomField.getText().trim();
        String spec = specialiteField.getText().trim();
        String clin = cliniqueField.getText().trim();
        String email = emailField.getText().trim();
        String tel = telephoneField.getText().trim();

        try {
            if (SessionManager.getIdMedecin() > 0 && !nom.isEmpty()) {
                medecinDAO.mettreAJourProfilMedecin(SessionManager.getIdMedecin(), nom, spec, clin, email, tel);
                String nomFinal = nom.startsWith("Dr.") ? nom : "Dr. " + nom;
                SessionManager.ouvrirSession(
                        SessionManager.getIdUser(),
                        SessionManager.getIdFamille(),
                        SessionManager.getIdMedecin(),
                        nomFinal,
                        email,
                        SessionManager.getRole(),
                        spec + " · " + clin
                );
                bandeauCliniqueLabel.setText(clin + " — " + spec);
                titreNomLabel.setText(nomFinal);
                sousTitreSpecLabel.setText(spec + " · Compte vérifié");
                mettreAJourInitiales(nomFinal);
                if (feedbackLabel != null) {
                    feedbackLabel.setStyle("-fx-text-fill: #15803D; -fx-font-size: 12px; -fx-font-weight: bold;");
                    feedbackLabel.setText("✓ Profil enregistré en base");
                }
                if (MainLayoutController.getInstance() != null) {
                    MainLayoutController.getInstance().mettreAJourNomUtilisateur(nomFinal);
                }
            }

            Alert ok = new Alert(Alert.AlertType.INFORMATION);
            ok.setTitle("KENEYA — Profil mis à jour");
            ok.setHeaderText("Informations enregistrées");
            ok.setContentText("Votre fiche professionnelle (" + nom + ") a bien été mise à jour en base.");
            ok.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            Alert err = new Alert(Alert.AlertType.ERROR);
            err.setTitle("KENEYA — Erreur");
            err.setHeaderText("Impossible de mettre à jour le profil");
            err.setContentText(e.getMessage());
            err.showAndWait();
        }
    }
}