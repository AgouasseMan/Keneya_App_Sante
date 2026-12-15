package com.bigfive.keneya.util;

public class SessionManager {
    private static int idUser;
    private static int idFamille;
    private static int idMedecin;
    private static String nomComplet;
    private static String role; // "PATIENT", "MEDECIN", "ADMIN"

    public static void ouvrirSession(int userId, int familleId, int medecinId, String nom, String roleUtilisateur) {
        idUser = userId;
        idFamille = familleId;
        idMedecin = medecinId;
        nomComplet = nom;
        role = roleUtilisateur;
    }

    public static void fermerSession() {
        idUser = 0;
        idFamille = 0;
        idMedecin = 0;
        nomComplet = null;
        role = null;
    }

    public static int getIdUser() { return idUser; }
    public static int getIdFamille() { return idFamille; }
    public static int getIdMedecin() { return idMedecin; }
    public static String getNomComplet() { return nomComplet; }
    public static String getRole() { return role; }
}