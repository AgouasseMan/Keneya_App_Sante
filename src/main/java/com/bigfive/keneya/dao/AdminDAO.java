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
import com.bigfive.keneya.util.NotificationItem;

import java.security.SecureRandom;
import java.sql.*;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Couche d'accès aux données PostgreSQL pour l'espace Administrateur.
 */
public class AdminDAO {

    private static final SecureRandom RANDOM = new SecureRandom();

    public record CreationUtilisateurResult(int idUser, String motDePasseGenere) {
    }

    public record MedecinOption(int idMedecin, String libelle) {
        @Override
        public String toString() {
            return libelle;
        }
    }

    public record PatientSuiviResume(int idMembre, String nomComplet, String ageSexe,
                                     String groupeSanguin, String nomFamille, String niveauSuivi) {
    }

    private static String genererMotDePasseAleatoire(String nom) {
        String base = Normalizer.normalize(nom == null ? "" : nom, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^A-Za-z]", "")
                .toUpperCase();
        if (base.isEmpty()) {
            base = "KENEYA";
        }
        int num = 1000 + RANDOM.nextInt(9000);
        return base + "_" + num;
    }

    public record AdminDashboardKpis(int nbFamilles, int nbMembres,
                                     int nbMedecinsValides, int nbMedecinsAttente,
                                     int nbConsultations, int nbConsultationsTerminees) {
    }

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

                int idMedecin = rs.getInt("id_medecin");
                result.add(new DemandeMedecinItem(
                        idMedecin,
                        nomComplet.trim(),
                        rs.getString("numero_ordre"),
                        rs.getString("specialite"),
                        cliniqueAffiche,
                        "Dossier #" + idMedecin,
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

    public List<MedecinOption> listerMedecinsValides() throws SQLException {
        String sql = """
                SELECT m.id_medecin, u.prenom, u.nom, m.specialite
                FROM medecins m
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE m.statut_validation = 'VALIDE'
                  AND u.statut = 'ACTIF'
                ORDER BY u.nom, u.prenom
                """;
        List<MedecinOption> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String libelle = "Dr. " + rs.getString("prenom") + " " + rs.getString("nom")
                        + " — " + rs.getString("specialite");
                list.add(new MedecinOption(rs.getInt("id_medecin"), libelle));
            }
        }
        return list;
    }

    public List<PatientSuiviResume> listerPatientsSuivisParMedecinUser(int idUserMedecin) throws SQLException {
        String sqlId = "SELECT id_medecin FROM medecins WHERE id_user = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlId)) {
            ps.setInt(1, idUserMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return listerPatientsSuivisParMedecin(rs.getInt(1));
                }
            }
        }
        return List.of();
    }

    public List<PatientSuiviResume> listerPatientsSuivisParMedecin(int idMedecin) throws SQLException {
        if (idMedecin <= 0) return List.of();
        String sql = """
                SELECT DISTINCT mf.id_membre,
                       (mf.prenom || ' ' || mf.nom) AS nom_complet,
                       mf.date_naissance,
                       mf.sexe,
                       COALESCE(mf.groupe_sanguin, 'O+') AS groupe_sanguin,
                       COALESCE(f.nom_famille, 'Patient individuel') AS nom_famille,
                       COALESCE(mf.antecedents, 'RAS') AS antecedents
                FROM membres_famille mf
                LEFT JOIN familles f ON mf.id_famille = f.id_famille
                WHERE mf.id_medecin_referent = ?
                   OR f.id_medecin_referent = ?
                   OR EXISTS (
                       SELECT 1
                       FROM rendez_vous r
                       JOIN creneaux c ON r.id_creneau = c.id_creneau
                       WHERE r.id_membre = mf.id_membre AND c.id_medecin = ?
                   )
                ORDER BY nom_famille ASC, mf.id_membre ASC
                """;
        List<PatientSuiviResume> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            ps.setInt(2, idMedecin);
            ps.setInt(3, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(lirePatientSuiviResume(rs));
                }
            }
        }
        return list;
    }

    public List<PatientSuiviResume> listerMembresFamilleParChef(int idUserChef) throws SQLException {
        if (idUserChef <= 0) return List.of();
        String sql = """
                SELECT mf.id_membre,
                       (mf.prenom || ' ' || mf.nom) AS nom_complet,
                       mf.date_naissance,
                       mf.sexe,
                       COALESCE(mf.groupe_sanguin, 'O+') AS groupe_sanguin,
                       mf.lien_parente AS nom_famille,
                       COALESCE(mf.antecedents, 'RAS') AS antecedents
                FROM membres_famille mf
                LEFT JOIN familles f ON mf.id_famille = f.id_famille
                WHERE f.id_chef_famille = ? OR mf.id_user = ?
                ORDER BY mf.id_membre ASC
                """;
        List<PatientSuiviResume> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUserChef);
            ps.setInt(2, idUserChef);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(lirePatientSuiviResume(rs));
                }
            }
        }
        return list;
    }

    private static PatientSuiviResume lirePatientSuiviResume(ResultSet rs) throws SQLException {
        java.sql.Date dn = rs.getDate("date_naissance");
        int age = (dn != null) ? Math.max(0, java.time.LocalDate.now().getYear() - dn.toLocalDate().getYear()) : 0;
        String ageSexe = age + " ans · " + rs.getString("sexe");
        String antecedents = rs.getString("antecedents");
        String niveau = (antecedents != null && antecedents.contains("[À SURVEILLER]"))
                ? "À surveiller"
                : "Régulier";
        return new PatientSuiviResume(
                rs.getInt("id_membre"),
                rs.getString("nom_complet"),
                ageSexe,
                rs.getString("groupe_sanguin"),
                rs.getString("nom_famille"),
                niveau
        );
    }

    public List<UtilisateurItem> listerUtilisateurs() throws SQLException {
        String sql = """
                SELECT u.id_user,
                       u.nom,
                       u.prenom,
                       u.role,
                       u.email,
                       u.telephone,
                       u.statut,
                       COALESCE(f.nom_famille, CASE WHEN u.role = 'PATIENT' THEN 'Patient individuel' ELSE '' END) AS nom_famille,
                       (f.id_famille IS NOT NULL) AS est_chef_famille,
                       COALESCE(f.id_medecin_referent, mf_ind.id_medecin_referent) AS id_medecin_referent,
                       CASE
                           WHEN u.role = 'PATIENT'
                               THEN COALESCE('Dr. ' || COALESCE(um.prenom, um_ind.prenom) || ' ' || COALESCE(um.nom, um_ind.nom), 'Non assigné')
                           WHEN u.role = 'MEDECIN' THEN (
                               SELECT CASE
                                          WHEN COUNT(DISTINCT mf.id_membre) <= 1
                                              THEN COUNT(DISTINCT mf.id_membre) || ' patient suivi'
                                          ELSE COUNT(DISTINCT mf.id_membre) || ' patients suivis'
                                      END
                               FROM membres_famille mf
                               LEFT JOIN familles f3 ON mf.id_famille = f3.id_famille
                               WHERE mf.id_medecin_referent = med_u.id_medecin
                                  OR f3.id_medecin_referent = med_u.id_medecin
                                  OR EXISTS (
                                      SELECT 1
                                      FROM rendez_vous r3
                                      JOIN creneaux c3 ON r3.id_creneau = c3.id_creneau
                                      WHERE r3.id_membre = mf.id_membre AND c3.id_medecin = med_u.id_medecin
                                  )
                           )
                           ELSE '—'
                       END AS medecin_referent,
                       COALESCE((
                           SELECT TO_CHAR(MAX(c.date_creneau), 'DD/MM/YYYY')
                           FROM rendez_vous r
                           JOIN creneaux c ON r.id_creneau = c.id_creneau
                           LEFT JOIN medecins m ON c.id_medecin = m.id_medecin
                           LEFT JOIN membres_famille mf ON r.id_membre = mf.id_membre
                           LEFT JOIN familles f2 ON mf.id_famille = f2.id_famille
                           WHERE m.id_user = u.id_user OR f2.id_chef_famille = u.id_user OR mf.id_user = u.id_user
                       ), 'Aucune activité') AS derniere_activite
                FROM utilisateurs u
                LEFT JOIN familles f ON f.id_chef_famille = u.id_user
                LEFT JOIN medecins mf_ref ON f.id_medecin_referent = mf_ref.id_medecin
                LEFT JOIN utilisateurs um ON mf_ref.id_user = um.id_user
                LEFT JOIN membres_famille mf_ind ON mf_ind.id_user = u.id_user AND mf_ind.id_famille IS NULL
                LEFT JOIN medecins med_ind ON mf_ind.id_medecin_referent = med_ind.id_medecin
                LEFT JOIN utilisateurs um_ind ON med_ind.id_user = um_ind.id_user
                LEFT JOIN medecins med_u ON med_u.id_user = u.id_user
                ORDER BY u.id_user DESC
                """;

        List<UtilisateurItem> result = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String roleDb = rs.getString("role");
                boolean estChefFamille = rs.getBoolean("est_chef_famille");
                String roleUi = "PATIENT".equals(roleDb)
                        ? (estChefFamille ? "Famille" : "Patient")
                        : versRoleUi(roleDb);
                String nomComplet = ("MEDECIN".equals(roleDb) ? "Dr. " : "")
                        + rs.getString("prenom") + " " + rs.getString("nom");
                int idMedRef = rs.getObject("id_medecin_referent") != null ? rs.getInt("id_medecin_referent") : 0;

                result.add(new UtilisateurItem(
                        rs.getInt("id_user"),
                        nomComplet.trim(),
                        roleUi,
                        rs.getString("email"),
                        rs.getString("telephone"),
                        rs.getString("derniere_activite"),
                        versStatutCompteUi(rs.getString("statut")),
                        rs.getString("nom_famille"),
                        idMedRef,
                        rs.getString("medecin_referent")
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

    public CreationUtilisateurResult creerUtilisateur(String nomComplet, String roleUi, String email, String telephone, String statutUi) throws SQLException {
        return creerUtilisateur(nomComplet, roleUi, email, telephone, statutUi, null);
    }

    public CreationUtilisateurResult creerUtilisateur(String nomComplet, String roleUi, String email, String telephone,
                                                      String statutUi, Integer idMedecinReferent) throws SQLException {
        String[] parts = decouperNomComplet(nomComplet);
        String prenom = parts[0];
        String nom = parts[1];
        String roleDb = versRoleDb(roleUi);
        if ("ADMIN".equals(roleDb)) {
            throw new SQLException("Seuls ADON, ADOU, AGAMAH, AKRE et ALLADAYE peuvent être administrateurs.");
        }
        String statutDb = versStatutCompteDb(statutUi);
        String tel = (telephone == null || telephone.isBlank()) ? "+225 00 00 00 00 00" : telephone.trim();
        String motDePasseUnique = genererMotDePasseAleatoire(nom);

        String sqlUser = """
                INSERT INTO utilisateurs (nom, prenom, email, telephone, mot_de_passe, role, statut)
                VALUES (?, ?, ?, ?, ?, ?, ?)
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
                    ps.setString(5, motDePasseUnique);
                    ps.setString(6, roleDb);
                    ps.setString(7, statutDb);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Échec de création de l'utilisateur.");
                        }
                        idUser = rs.getInt(1);
                    }
                }

                if ("PATIENT".equals(roleDb)) {
                    boolean creerFamille = "Famille".equalsIgnoreCase(roleUi);
                    if (creerFamille) {
                        int idFamille;
                        String sqlFamille = "INSERT INTO familles (nom_famille, id_chef_famille, id_medecin_referent) VALUES (?, ?, ?) RETURNING id_famille";
                        try (PreparedStatement psFam = conn.prepareStatement(sqlFamille)) {
                            psFam.setString(1, "Famille " + nom);
                            psFam.setInt(2, idUser);
                            if (idMedecinReferent != null && idMedecinReferent > 0) {
                                psFam.setInt(3, idMedecinReferent);
                            } else {
                                psFam.setNull(3, Types.INTEGER);
                            }
                            try (ResultSet rsFam = psFam.executeQuery()) {
                                rsFam.next();
                                idFamille = rsFam.getInt(1);
                            }
                        }

                        String sqlMembre = """
                                INSERT INTO membres_famille (id_famille, id_user, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents)
                                VALUES (?, ?, ?, ?, DATE '1990-01-01', 'M', 'O+', 'Chef de famille', 'Aucune', 'RAS')
                                """;
                        try (PreparedStatement psMem = conn.prepareStatement(sqlMembre)) {
                            psMem.setInt(1, idFamille);
                            psMem.setInt(2, idUser);
                            psMem.setString(3, nom);
                            psMem.setString(4, prenom);
                            psMem.executeUpdate();
                        }
                    } else {
                        String sqlPatientInd = """
                                INSERT INTO membres_famille (id_famille, id_user, id_medecin_referent, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents)
                                VALUES (NULL, ?, ?, ?, ?, DATE '1995-01-01', 'M', 'O+', 'Patient individuel', 'Aucune', 'RAS')
                                """;
                        try (PreparedStatement psInd = conn.prepareStatement(sqlPatientInd)) {
                            psInd.setInt(1, idUser);
                            if (idMedecinReferent != null && idMedecinReferent > 0) {
                                psInd.setInt(2, idMedecinReferent);
                            } else {
                                psInd.setNull(2, Types.INTEGER);
                            }
                            psInd.setString(3, nom);
                            psInd.setString(4, prenom);
                            psInd.executeUpdate();
                        }
                    }
                }

                conn.commit();
                return new CreationUtilisateurResult(idUser, motDePasseUnique);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void modifierUtilisateur(int idUser, String nomComplet, String roleUi, String email, String telephone, String statutUi) throws SQLException {
        modifierUtilisateur(idUser, nomComplet, roleUi, email, telephone, statutUi, null);
    }

    public void modifierUtilisateur(int idUser, String nomComplet, String roleUi, String email, String telephone,
                                    String statutUi, Integer idMedecinReferent) throws SQLException {
        String[] parts = decouperNomComplet(nomComplet);
        String prenom = parts[0];
        String nom = parts[1];
        String roleDb = versRoleDb(roleUi);
        String emailClean = email.trim().toLowerCase();
        if ("ADMIN".equals(roleDb) && !AuthDAO.ADMINS_AUTORISES.contains(emailClean)) {
            throw new SQLException("Seuls ADON, ADOU, AGAMAH, AKRE et ALLADAYE peuvent détenir le rôle Administrateur.");
        }
        String statutDb = versStatutCompteDb(statutUi);
        String tel = (telephone == null || telephone.isBlank()) ? "+225 00 00 00 00 00" : telephone.trim();

        String sql = """
                UPDATE utilisateurs
                SET nom = ?, prenom = ?, role = ?, email = ?, telephone = ?, statut = ?
                WHERE id_user = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, nom);
                    ps.setString(2, prenom);
                    ps.setString(3, roleDb);
                    ps.setString(4, email.trim());
                    ps.setString(5, tel);
                    ps.setString(6, statutDb);
                    ps.setInt(7, idUser);
                    ps.executeUpdate();
                }

                if ("PATIENT".equals(roleDb) && idMedecinReferent != null && idMedecinReferent > 0) {
                    try (PreparedStatement psFam = conn.prepareStatement(
                            "UPDATE familles SET id_medecin_referent = ? WHERE id_chef_famille = ?")) {
                        psFam.setInt(1, idMedecinReferent);
                        psFam.setInt(2, idUser);
                        psFam.executeUpdate();
                    }
                    try (PreparedStatement psInd = conn.prepareStatement(
                            "UPDATE membres_famille SET id_medecin_referent = ? WHERE id_user = ? AND id_famille IS NULL")) {
                        psInd.setInt(1, idMedecinReferent);
                        psInd.setInt(2, idUser);
                        psInd.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void supprimerUtilisateur(int idUser) throws SQLException {
        String sqlCheck = "SELECT email, role FROM utilisateurs WHERE id_user = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
                psCheck.setInt(1, idUser);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next() && "ADMIN".equalsIgnoreCase(rs.getString("role"))) {
                        String email = rs.getString("email");
                        if (email != null && AuthDAO.ADMINS_AUTORISES.contains(email.trim().toLowerCase())) {
                            throw new SQLException("Les comptes des 5 administrateurs autorisés ne peuvent pas être supprimés.");
                        }
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM utilisateurs WHERE id_user = ?")) {
                ps.setInt(1, idUser);
                ps.executeUpdate();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. DASHBOARD ADMIN (STATISTIQUES & ACTIVITES)
    // -------------------------------------------------------------------------

    public AdminDashboardKpis chargerDashboardKpis() throws SQLException {
        int nbFamilles = 0, nbMembres = 0, nbMedecinsValides = 0, nbMedecinsAttente = 0, nbConsultations = 0, nbConsultationsTerminees = 0;
        String sql = """
                SELECT (SELECT COUNT(*) FROM familles) AS nb_familles,
                       (SELECT COUNT(*) FROM membres_famille) AS nb_membres,
                       (SELECT COUNT(*) FROM medecins WHERE statut_validation = 'VALIDE') AS nb_med_valides,
                       (SELECT COUNT(*) FROM medecins WHERE statut_validation = 'EN_ATTENTE') AS nb_med_attente,
                       (SELECT COUNT(*) FROM rendez_vous WHERE statut <> 'ANNULE') AS nb_rdv_actifs,
                       (SELECT COUNT(*) FROM rendez_vous WHERE statut = 'TERMINE') AS nb_rdv_termines
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                nbFamilles = rs.getInt("nb_familles");
                nbMembres = rs.getInt("nb_membres");
                nbMedecinsValides = rs.getInt("nb_med_valides");
                nbMedecinsAttente = rs.getInt("nb_med_attente");
                nbConsultations = rs.getInt("nb_rdv_actifs");
                nbConsultationsTerminees = rs.getInt("nb_rdv_termines");
            }
        }
        return new AdminDashboardKpis(nbFamilles, nbMembres, nbMedecinsValides, nbMedecinsAttente, nbConsultations, nbConsultationsTerminees);
    }

    public List<NotificationItem> listerNotificationsAdmin() throws SQLException {
        List<NotificationItem> notifs = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlMed = """
                    SELECT ('Dr. ' || u.prenom || ' ' || u.nom) AS nom, m.specialite, m.clinique
                    FROM medecins m
                    JOIN utilisateurs u ON m.id_user = u.id_user
                    WHERE m.statut_validation = 'EN_ATTENTE'
                    ORDER BY m.id_medecin DESC
                    LIMIT 4
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sqlMed);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    notifs.add(new NotificationItem(
                            "#D97706",
                            "Validation médecin en attente",
                            rs.getString("nom") + " · " + rs.getString("specialite"),
                            rs.getString("clinique"),
                            "/fxml/admin_validations.fxml",
                            "Validation médecins",
                            1
                    ));
                }
            }

            String sqlRdv = """
                    SELECT (mf.prenom || ' ' || mf.nom) AS patient,
                           r.statut,
                           TO_CHAR(c.date_creneau, 'DD/MM/YYYY') || ' · ' || TO_CHAR(c.heure_debut, 'HH24"h"MI') AS date_txt
                    FROM rendez_vous r
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    ORDER BY r.id_rdv DESC
                    LIMIT 3
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sqlRdv);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    notifs.add(new NotificationItem(
                            "#2563EB",
                            "Rendez-vous (" + rs.getString("statut").toLowerCase() + ")",
                            rs.getString("patient"),
                            rs.getString("date_txt"),
                            "/fxml/admin_historique.fxml",
                            "Historique",
                            5
                    ));
                }
            }
        }
        return notifs;
    }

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
                           ('Dossier #' || m.id_medecin) AS date_txt,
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
                       ('Dossier #' || m.id_medecin) AS date_txt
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
