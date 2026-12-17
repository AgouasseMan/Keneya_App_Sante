package com.bigfive.keneya.dao;

import com.bigfive.keneya.config.DatabaseConnection;
import com.bigfive.keneya.controller.AdminCliniquesController.CliniqueItem;
import com.bigfive.keneya.controller.AdminDashboardController.ActiviteRecenteItem;
import com.bigfive.keneya.controller.AdminHistoriqueController.JournalItem;
import com.bigfive.keneya.controller.AdminParametresController.SauvegardeItem;
import com.bigfive.keneya.controller.AdminReferentielController.CliniqueRefItem;
import com.bigfive.keneya.controller.AdminReferentielController.SpecialiteItem;
import com.bigfive.keneya.controller.AdminUtilisateursController.UtilisateurItem;
import com.bigfive.keneya.controller.AdminValidationsController.DemandeMedecinItem;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Couche d'accès aux données PostgreSQL pour l'espace Administrateur.
 */
public class AdminDAO {

    private static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // -------------------------------------------------------------------------
    // 1. VALIDATIONS MEDECINS
    // -------------------------------------------------------------------------

    public List<DemandeMedecinItem> listerDemandesMedecins() throws SQLException {
        String sql = """
                SELECT m.id_medecin,
                       u.nom,
                       u.prenom,
                       m.numero_ordre,
                       m.specialite,
                       m.clinique,
                       m.ville,
                       m.statut_validation,
                       u.email,
                       u.telephone
                FROM medecins m
                JOIN utilisateurs u ON m.id_user = u.id_user
                ORDER BY CASE m.statut_validation
                             WHEN 'EN_ATTENTE' THEN 0
                             WHEN 'VALIDE' THEN 1
                             ELSE 2
                         END,
                         m.id_medecin DESC
                """;

        List<DemandeMedecinItem> result = new ArrayList<>();
        String dateAuj = LocalDate.now().format(DATE_FR);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String nomComplet = "Dr. " + rs.getString("prenom") + " " + rs.getString("nom");
                String clinique = rs.getString("clinique");
                String ville = rs.getString("ville");
                String cliniqueAffiche = (ville != null && !ville.isBlank() && !clinique.contains(ville))
                        ? clinique + " (" + ville + ")"
                        : clinique;

                result.add(new DemandeMedecinItem(
                        rs.getInt("id_medecin"),
                        nomComplet.trim(),
                        rs.getString("numero_ordre"),
                        rs.getString("specialite"),
                        cliniqueAffiche,
                        dateAuj,
                        versStatutValidationUi(rs.getString("statut_validation")),
                        rs.getString("email"),
                        rs.getString("telephone")
                ));
            }
        }
        return result;
    }

    public void validerOuRefuserMedecin(int idMedecin, boolean valider) throws SQLException {
        String statutDb = valider ? "VALIDE" : "REFUSE";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_valider_medecin(?, ?)")) {
            cs.setInt(1, idMedecin);
            cs.setString(2, statutDb);
            cs.execute();
        }
    }

    // -------------------------------------------------------------------------
    // 2. GESTION DES UTILISATEURS
    // -------------------------------------------------------------------------

    public List<UtilisateurItem> listerUtilisateurs() throws SQLException {
        String sql = """
                SELECT id_user, nom, prenom, role, email, telephone, statut
                FROM utilisateurs
                ORDER BY id_user DESC
                """;

        List<UtilisateurItem> result = new ArrayList<>();
        String dateAuj = LocalDate.now().format(DATE_FR);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String roleDb = rs.getString("role");
                String nomComplet = ("MEDECIN".equals(roleDb) ? "Dr. " : "")
                        + rs.getString("prenom") + " " + rs.getString("nom");

                result.add(new UtilisateurItem(
                        rs.getInt("id_user"),
                        nomComplet.trim(),
                        versRoleUi(roleDb),
                        rs.getString("email"),
                        rs.getString("telephone"),
                        dateAuj,
                        versStatutCompteUi(rs.getString("statut"))
                ));
            }
        }
        return result;
    }

    public void changerStatutUtilisateur(int idUser, boolean activer) throws SQLException {
        String statutDb = activer ? "ACTIF" : "SUSPENDU";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_changer_statut_utilisateur(?, ?)")) {
            cs.setInt(1, idUser);
            cs.setString(2, statutDb);
            cs.execute();
        }
    }

    public int creerUtilisateur(String nomComplet, String roleUi, String email, String telephone, String statutUi) throws SQLException {
        String[] parts = decouperNomComplet(nomComplet);
        String prenom = parts[0];
        String nom = parts[1];
        String roleDb = versRoleDb(roleUi);
        String statutDb = versStatutCompteDb(statutUi);
        String tel = (telephone == null || telephone.isBlank()) ? "+225 00 00 00 00 00" : telephone.trim();

        String sqlUser = """
                INSERT INTO utilisateurs (nom, prenom, email, telephone, mot_de_passe, role, statut)
                VALUES (?, ?, ?, ?, 'Passer123!', ?, ?)
                RETURNING id_user
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idUser;
                try (PreparedStatement ps = conn.prepareStatement(sqlUser)) {
                    ps.setString(1, nom);
                    ps.setString(2, prenom);
                    ps.setString(3, email.trim());
                    ps.setString(4, tel);
                    ps.setString(5, roleDb);
                    ps.setString(6, statutDb);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Échec de création de l'utilisateur.");
                        }
                        idUser = rs.getInt(1);
                    }
                }

                if ("PATIENT".equals(roleDb)) {
                    int idFamille;
                    String sqlFamille = "INSERT INTO familles (nom_famille, id_chef_famille) VALUES (?, ?) RETURNING id_famille";
                    try (PreparedStatement psFam = conn.prepareStatement(sqlFamille)) {
                        psFam.setString(1, "Famille " + nom);
                        psFam.setInt(2, idUser);
                        try (ResultSet rsFam = psFam.executeQuery()) {
                            rsFam.next();
                            idFamille = rsFam.getInt(1);
                        }
                    }

                    String sqlMembre = """
                            INSERT INTO membres_famille (id_famille, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents)
                            VALUES (?, ?, ?, DATE '1990-01-01', 'M', 'O+', 'Chef de famille', 'Aucune', 'RAS')
                            """;
                    try (PreparedStatement psMem = conn.prepareStatement(sqlMembre)) {
                        psMem.setInt(1, idFamille);
                        psMem.setString(2, nom);
                        psMem.setString(3, prenom);
                        psMem.executeUpdate();
                    }
                }

                conn.commit();
                return idUser;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void modifierUtilisateur(int idUser, String nomComplet, String roleUi, String email, String telephone, String statutUi) throws SQLException {
        String[] parts = decouperNomComplet(nomComplet);
        String prenom = parts[0];
        String nom = parts[1];
        String roleDb = versRoleDb(roleUi);
        String statutDb = versStatutCompteDb(statutUi);
        String tel = (telephone == null || telephone.isBlank()) ? "+225 00 00 00 00 00" : telephone.trim();

        String sql = """
                UPDATE utilisateurs
                SET nom = ?, prenom = ?, role = ?, email = ?, telephone = ?, statut = ?
                WHERE id_user = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nom);
            ps.setString(2, prenom);
            ps.setString(3, roleDb);
            ps.setString(4, email.trim());
            ps.setString(5, tel);
            ps.setString(6, statutDb);
            ps.setInt(7, idUser);
            ps.executeUpdate();
        }
    }

    public void supprimerUtilisateur(int idUser) throws SQLException {
        String sql = "DELETE FROM utilisateurs WHERE id_user = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUser);
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // 3. DASHBOARD ADMIN (STATISTIQUES & ACTIVITES)
    // -------------------------------------------------------------------------

    public Map<String, Integer> listerRepartitionSpecialites() throws SQLException {
        String sql = """
                SELECT specialite, COUNT(*) AS nb
                FROM medecins
                GROUP BY specialite
                ORDER BY nb DESC, specialite ASC
                """;
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("specialite"), rs.getInt("nb"));
            }
        }
        return map;
    }

    public Map<String, Integer> listerRepartitionRoles() throws SQLException {
        String sql = """
                SELECT role, COUNT(*) AS nb
                FROM utilisateurs
                GROUP BY role
                """;
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("role"), rs.getInt("nb"));
            }
        }
        return map;
    }

    public List<ActiviteRecenteItem> listerActivitesRecentes() throws SQLException {
        String sql = """
                (
                    SELECT ('Dr. ' || u.prenom || ' ' || u.nom) AS utilisateur,
                           'Médecin' AS role,
                           ('Dossier praticien (' || m.specialite || ') · ' || m.statut_validation) AS action,
                           TO_CHAR(CURRENT_DATE, 'DD/MM/YYYY') AS date_txt,
                           m.id_medecin AS ordre_tri
                    FROM medecins m
                    JOIN utilisateurs u ON m.id_user = u.id_user
                    ORDER BY m.id_medecin DESC
                    LIMIT 3
                )
                UNION ALL
                (
                    SELECT (mf.prenom || ' ' || mf.nom) AS utilisateur,
                           'Patient' AS role,
                           ('Rendez-vous ' || LOWER(r.statut) || ' : ' || r.motif) AS action,
                           TO_CHAR(c.date_creneau, 'DD/MM/YYYY') || ' · ' || TO_CHAR(c.heure_debut, 'HH24"h"MI') AS date_txt,
                           r.id_rdv AS ordre_tri
                    FROM rendez_vous r
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    ORDER BY r.id_rdv DESC
                    LIMIT 3
                )
                """;

        List<ActiviteRecenteItem> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new ActiviteRecenteItem(
                        rs.getString("utilisateur"),
                        rs.getString("role"),
                        rs.getString("action"),
                        rs.getString("date_txt")
                ));
            }
        }
        return items;
    }

    // -------------------------------------------------------------------------
    // 4. REFERENTIEL MEDICAL & CLINIQUES
    // -------------------------------------------------------------------------

    public List<SpecialiteItem> listerSpecialites() throws SQLException {
        String sql = "SELECT id_specialite, nom, description, statut FROM specialites ORDER BY nom ASC";
        List<SpecialiteItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new SpecialiteItem(
                        rs.getInt("id_specialite"),
                        rs.getString("nom"),
                        rs.getString("description"),
                        rs.getString("statut")
                ));
            }
        }
        return list;
    }

    public void enregistrerSpecialite(int idSpecialite, String nom, String description, String statut) throws SQLException {
        String sql = idSpecialite > 0
                ? "UPDATE specialites SET nom = ?, description = ?, statut = ? WHERE id_specialite = ?"
                : "INSERT INTO specialites (nom, description, statut) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nom.trim());
            ps.setString(2, description.trim());
            ps.setString(3, statut);
            if (idSpecialite > 0) {
                ps.setInt(4, idSpecialite);
            }
            ps.executeUpdate();
        }
    }

    public List<CliniqueRefItem> listerCliniquesRef() throws SQLException {
        String sql = "SELECT id_clinique, nom, ville, commune, adresse, telephone, statut FROM cliniques ORDER BY nom ASC";
        List<CliniqueRefItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CliniqueRefItem(
                        rs.getInt("id_clinique"),
                        rs.getString("nom"),
                        rs.getString("ville"),
                        rs.getString("commune"),
                        rs.getString("adresse"),
                        rs.getString("telephone"),
                        rs.getString("statut")
                ));
            }
        }
        return list;
    }

    public List<CliniqueItem> listerCliniques() throws SQLException {
        String sql = "SELECT id_clinique, nom, ville, commune, adresse, telephone, statut FROM cliniques ORDER BY nom ASC";
        List<CliniqueItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CliniqueItem(
                        rs.getInt("id_clinique"),
                        rs.getString("nom"),
                        rs.getString("ville"),
                        rs.getString("commune"),
                        rs.getString("adresse"),
                        rs.getString("telephone"),
                        rs.getString("statut")
                ));
            }
        }
        return list;
    }

    public void enregistrerClinique(int idClinique, String nom, String ville, String commune,
                                    String adresse, String telephone, String statut) throws SQLException {
        String sql = idClinique > 0
                ? "UPDATE cliniques SET nom = ?, ville = ?, commune = ?, adresse = ?, telephone = ?, statut = ? WHERE id_clinique = ?"
                : "INSERT INTO cliniques (nom, ville, commune, adresse, telephone, statut) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nom.trim());
            ps.setString(2, ville.trim());
            ps.setString(3, commune.trim());
            ps.setString(4, adresse.trim());
            ps.setString(5, telephone.trim());
            ps.setString(6, statut);
            if (idClinique > 0) {
                ps.setInt(7, idClinique);
            }
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // 5. HISTORIQUE / JOURNAL D'ACTIVITE
    // -------------------------------------------------------------------------

    public List<JournalItem> listerJournalHistorique() throws SQLException {
        String sql = """
                SELECT ('Dr. ' || u.prenom || ' ' || u.nom) AS utilisateur,
                       'Médecin' AS role,
                       ('Inscription / validation praticien (' || m.specialite || ') · ' || m.statut_validation) AS action,
                       'Validation médecins' AS module,
                       TO_CHAR(CURRENT_DATE, 'DD/MM/YYYY') || ' · 09h00' AS date_txt
                FROM medecins m
                JOIN utilisateurs u ON m.id_user = u.id_user

                UNION ALL

                SELECT (mf.prenom || ' ' || mf.nom) AS utilisateur,
                       'Patient' AS role,
                       ('Rendez-vous ' || LOWER(r.statut) || ' : ' || r.motif) AS action,
                       'Consultations' AS module,
                       TO_CHAR(c.date_creneau, 'DD/MM/YYYY') || ' · ' || TO_CHAR(c.heure_debut, 'HH24"h"MI') AS date_txt
                FROM rendez_vous r
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                JOIN creneaux c ON r.id_creneau = c.id_creneau

                UNION ALL

                SELECT (mf.prenom || ' ' || mf.nom) AS utilisateur,
                       'Patient' AS role,
                       ('Facture ' || f.numero_facture || ' (' || f.montant::INT || ' FCFA) · ' || f.statut_paiement) AS action,
                       'Facturation' AS module,
                       TO_CHAR(COALESCE(f.date_paiement::DATE, c.date_creneau), 'DD/MM/YYYY') || ' · 10h00' AS date_txt
                FROM factures f
                JOIN rendez_vous r ON f.id_rdv = r.id_rdv
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                JOIN creneaux c ON r.id_creneau = c.id_creneau

                UNION ALL

                SELECT 'Système' AS utilisateur,
                       'Système' AS role,
                       ('Sauvegarde ' || LOWER(type_sauvegarde) || ' (' || taille || ') · ' || etat) AS action,
                       'Sauvegardes' AS module,
                       date_sauvegarde AS date_txt
                FROM sauvegardes_historique
                """;
        List<JournalItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new JournalItem(
                        rs.getString("utilisateur"),
                        rs.getString("role"),
                        rs.getString("action"),
                        rs.getString("module"),
                        rs.getString("date_txt")
                ));
            }
        }
        return list;
    }

    // -------------------------------------------------------------------------
    // 6. PARAMETRES & SAUVEGARDES
    // -------------------------------------------------------------------------

    public Map<String, String> chargerParametres() throws SQLException {
        String sql = "SELECT cle, valeur FROM parametres_plateforme";
        Map<String, String> map = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("cle"), rs.getString("valeur"));
            }
        }
        return map;
    }

    public void sauvegarderParametre(String cle, String valeur) throws SQLException {
        String sql = """
                INSERT INTO parametres_plateforme (cle, valeur)
                VALUES (?, ?)
                ON CONFLICT (cle) DO UPDATE SET valeur = EXCLUDED.valeur
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cle);
            ps.setString(2, valeur);
            ps.executeUpdate();
        }
    }

    public List<SauvegardeItem> listerSauvegardes() throws SQLException {
        String sql = "SELECT date_sauvegarde, type_sauvegarde, duree, taille, etat FROM sauvegardes_historique ORDER BY id_sauvegarde DESC";
        List<SauvegardeItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new SauvegardeItem(
                        rs.getString("date_sauvegarde"),
                        rs.getString("type_sauvegarde"),
                        rs.getString("duree"),
                        rs.getString("taille"),
                        rs.getString("etat")
                ));
            }
        }
        return list;
    }

    public void enregistrerSauvegarde(String date, String type, String duree, String taille, String etat) throws SQLException {
        String sql = "INSERT INTO sauvegardes_historique (date_sauvegarde, type_sauvegarde, duree, taille, etat) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, date);
            ps.setString(2, type);
            ps.setString(3, duree);
            ps.setString(4, taille);
            ps.setString(5, etat);
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // HELPERS DE MAPPING UI <-> POSTGRESQL
    // -------------------------------------------------------------------------

    private static String versStatutValidationUi(String db) {
        if ("VALIDE".equalsIgnoreCase(db)) return "Validé";
        if ("REFUSE".equalsIgnoreCase(db)) return "Refusé";
        return "En attente";
    }

    private static String versRoleUi(String db) {
        if ("ADMIN".equalsIgnoreCase(db)) return "Administrateur";
        if ("MEDECIN".equalsIgnoreCase(db)) return "Médecin";
        return "Famille";
    }

    private static String versRoleDb(String ui) {
        if ("Administrateur".equalsIgnoreCase(ui)) return "ADMIN";
        if ("Médecin".equalsIgnoreCase(ui)) return "MEDECIN";
        return "PATIENT";
    }

    private static String versStatutCompteUi(String db) {
        return "SUSPENDU".equalsIgnoreCase(db) ? "Suspendu" : "Actif";
    }

    private static String versStatutCompteDb(String ui) {
        return "Suspendu".equalsIgnoreCase(ui) ? "SUSPENDU" : "ACTIF";
    }

    private static String[] decouperNomComplet(String nomComplet) {
        String clean = nomComplet == null ? "" : nomComplet.replace("Dr.", "").trim();
        if (clean.isEmpty()) {
            return new String[]{"Utilisateur", "KENEYA"};
        }
        String[] parts = clean.split("\\s+", 2);
        if (parts.length == 1) {
            return new String[]{parts[0], parts[0]};
        }
        return new String[]{parts[0], parts[1]};
    }
}
