package com.bigfive.keneya.util;

public class SessionUtilisateur {
    private static int idUtilisateur;
    private static String nomComplet;
    private static String role; // "PATIENT", "MEDECIN", "ADMIN"

    public static void ouvrirSession(int id, String nom, String roleUtilisateur) {
        idUtilisateur = id;
        nomComplet = nom;
        role = roleUtilisateur;
    }

    public static void fermerSession() {
        idUtilisateur = 0;
        nomComplet = null;
        role = null;
    }

    public static int getIdUtilisateur() { return idUtilisateur; }
    public static String getNomComplet() { return nomComplet; }
    public static String getRole() { return role; }
}