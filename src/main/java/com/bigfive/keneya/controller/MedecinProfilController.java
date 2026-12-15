package com.bigfive.keneya.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class MedecinProfilController {

    @FXML private Label avatarInitialesLabel;
    @FXML private Label titreNomLabel;
    @FXML private Label sousTitreSpecLabel;

    @FXML private TextField nomField;
    @FXML private TextField ordreField;
    @FXML private TextField specialiteField;
    @FXML private TextField cliniqueField;
    @FXML private TextField emailField;
    @FXML private TextField telephoneField;

    @FXML
    private void handleEnregistrerProfil() {
        String nom = nomField.getText().trim();
        String spec = specialiteField.getText().trim();
        if (!nom.isEmpty()) {
            titreNomLabel.setText(nom);
            sousTitreSpecLabel.setText(spec + " · Compte vérifié");
            if (MainLayoutController.getInstance() != null) {
                MainLayoutController.getInstance().mettreAJourNomUtilisateur(nom);
            }
        }

        Alert ok = new Alert(Alert.AlertType.INFORMATION);
        ok.setTitle("KENEYA — Profil mis à jour");
        ok.setHeaderText("Informations enregistrées");
        ok.setContentText("Votre fiche professionnelle (" + nom + ") a bien été mise à jour.");
        ok.showAndWait();
    }
}