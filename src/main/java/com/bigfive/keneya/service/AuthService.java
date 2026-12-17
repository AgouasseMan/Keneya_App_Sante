package com.bigfive.keneya.service;

import com.bigfive.keneya.dao.AuthDAO;
import com.bigfive.keneya.dao.AuthDAO.AuthResult;
import com.bigfive.keneya.util.SessionManager;

import java.time.LocalDate;
import java.util.List;

/**
 * Couche métier pour l'authentification, l'inscription et la gestion de session.
 */
public class AuthService {

    private final AuthDAO authDAO;

    public AuthService() {
        this(new AuthDAO());
    }

    public AuthService(AuthDAO authDAO) {
        this.authDAO = authDAO;
    }

    public AuthResult authentifier(String email, String motDePasse, String roleAttendu) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
            return AuthResult.erreur("Veuillez renseigner votre e-mail et votre mot de passe.");
        }
        if (!estEmailValide(email)) {
            return AuthResult.erreur("Format d'adresse e-mail invalide.");
        }
        return authDAO.authentifier(email.trim(), motDePasse, roleAttendu);
    }

    public AuthResult inscrirePatient(String nom, String prenom, String email, String telephone,
                                      String motDePasse, String nomFamille, LocalDate dateNaissance,
                                      String sexe, String groupeSanguin) {
        String err = validerChampsCommuns(nom, prenom, email, telephone, motDePasse);
        if (err != null) {
            return AuthResult.erreur(err);
        }
        String foyer = (nomFamille == null || nomFamille.isBlank()) ? "Famille " + nom.trim() : nomFamille.trim();
        LocalDate dob = (dateNaissance != null) ? dateNaissance : LocalDate.of(1995, 1, 1);
        if (dob.isAfter(LocalDate.now())) {
            return AuthResult.erreur("La date de naissance ne peut pas être dans le futur.");
        }
        String sexeValide = "F".equalsIgnoreCase(sexe) ? "F" : "M";
        String groupeValide = (groupeSanguin == null || groupeSanguin.isBlank()) ? "O+" : groupeSanguin.trim();

        return authDAO.inscrirePatient(nom, prenom, email, telephone, motDePasse, foyer, dob, sexeValide, groupeValide);
    }

    public AuthResult inscrireMedecin(String nom, String prenom, String email, String telephone,
                                      String motDePasse, String specialite, String numeroOrdre,
                                      String clinique, String ville) {
        String err = validerChampsCommuns(nom, prenom, email, telephone, motDePasse);
        if (err != null) {
            return AuthResult.erreur(err);
        }
        if (numeroOrdre == null || numeroOrdre.isBlank()) {
            return AuthResult.erreur("Le numéro d'ordre est obligatoire pour un médecin.");
        }
        String specValide = (specialite == null || specialite.isBlank()) ? "Médecine Générale" : specialite.trim();
        String clinValide = (clinique == null || clinique.isBlank()) ? "Polyclinique PISAM Cocody" : clinique.trim();
        String villeValide = (ville == null || ville.isBlank()) ? "Abidjan" : ville.trim();

        return authDAO.inscrireMedecin(nom, prenom, email, telephone, motDePasse, specValide, numeroOrdre, clinValide, villeValide);
    }

    public List<String> listerSpecialitesActives() {
        List<String> specs = authDAO.listerNomsActifs("specialites");
        if (specs.isEmpty()) {
            return List.of("Médecine Générale", "Pédiatrie", "Cardiologie", "Gynécologie-Obstétrique", "Dermatologie");
        }
        return specs;
    }

    public List<String> listerCliniquesActives() {
        List<String> cliniques = authDAO.listerNomsActifs("cliniques");
        if (cliniques.isEmpty()) {
            return List.of("Polyclinique PISAM Cocody", "Clinique Farah Marcory");
        }
        return cliniques;
    }

    public void deconnecter() {
        SessionManager.fermerSession();
    }

    private static String validerChampsCommuns(String nom, String prenom, String email, String telephone, String motDePasse) {
        if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()
                || email == null || email.isBlank() || telephone == null || telephone.isBlank()
                || motDePasse == null || motDePasse.isBlank()) {
            return "Veuillez remplir tous les champs obligatoires (*).";
        }
        if (!estEmailValide(email)) {
            return "Veuillez saisir une adresse e-mail valide.";
        }
        if (motDePasse.length() < 4) {
            return "Le mot de passe doit contenir au moins 4 caractères.";
        }
        return null;
    }

    private static boolean estEmailValide(String email) {
        String e = email.trim();
        int at = e.indexOf('@');
        return at > 0 && e.indexOf('.', at) > at + 1;
    }
}
