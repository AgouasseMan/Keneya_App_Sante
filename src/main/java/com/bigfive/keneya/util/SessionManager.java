package com.bigfive.keneya.util;

/**
 * Contexte partagé de l'utilisateur authentifié pendant la session JavaFX.
 */
public class SessionManager {
    private static int idUser;
    private static int idFamille;
    private static int idMembre;
    private static int idMedecin;
    private static String nomComplet;
    private static String email;
    private static String role; // "PATIENT", "MEDECIN", "ADMIN"
    private static String sousTitreProfil;

    public static void ouvrirSession(int userId, int familleId, int medecinId, String nom, String roleUtilisateur) {
        ouvrirSession(userId, familleId, 0, medecinId, nom, null, roleUtilisateur, null);
    }

    public static void ouvrirSession(int userId, int familleId, int medecinId,
                                     String nom, String emailUtilisateur,
                                     String roleUtilisateur, String sousTitre) {
        ouvrirSession(userId, familleId, 0, medecinId, nom, emailUtilisateur, roleUtilisateur, sousTitre);
    }

    public static void ouvrirSession(int userId, int familleId, int membreId, int medecinId,
                                     String nom, String emailUtilisateur,
                                     String roleUtilisateur, String sousTitre) {
        idUser = userId;
        idFamille = familleId;
        idMembre = membreId;
        idMedecin = medecinId;
        nomComplet = nom;
        email = emailUtilisateur;
        role = roleUtilisateur;
        sousTitreProfil = sousTitre;
    }

    public static void fermerSession() {
        idUser = 0;
        idFamille = 0;
        idMembre = 0;
        idMedecin = 0;
        nomComplet = null;
        email = null;
        role = null;
        sousTitreProfil = null;
    }

    public static boolean estConnecte() {
        return idUser > 0 && role != null;
    }

    public static boolean estPatientActif() {
        return idFamille > 0 || idMembre > 0;
    }

    public static int getIdUser() { return idUser; }
    public static int getIdFamille() { return idFamille; }
    public static int getIdMembre() { return idMembre; }
    public static int getIdMedecin() { return idMedecin; }
    public static String getNomComplet() { return nomComplet; }
    public static String getEmail() { return email; }
    public static String getRole() { return role; }
    public static String getSousTitreProfil() { return sousTitreProfil; }
}
