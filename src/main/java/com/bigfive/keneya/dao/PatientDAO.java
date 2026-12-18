package com.bigfive.keneya.dao;

import com.bigfive.keneya.config.DatabaseConnection;
import com.bigfive.keneya.controller.PatientDashboardController.RendezVousItem;
import com.bigfive.keneya.controller.PatientDocumentsController.DocumentItem;
import com.bigfive.keneya.controller.PatientDossiersController.DocumentMedicalItem;
import com.bigfive.keneya.controller.PatientFacturesController.FacturePatientItem;
import com.bigfive.keneya.controller.PatientRendezVousController.RdvPatientItem;
import com.bigfive.keneya.controller.PatientVaccinationsController.VaccinItem;
import com.bigfive.keneya.util.NotificationItem;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Couche d'accès aux données PostgreSQL pour l'espace Patient / Famille.
 */
public class PatientDAO {

    private static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE_FR = DateTimeFormatter.ofPattern("HH'h'mm");

    public record MembreChoix(int idMembre, String nomComplet) {}

    public record MedecinChoix(int idMedecin, String libelle, String nomComplet,
                               String specialite, String clinique) {}

    public record MembreFamilleData(int idMembre, String initiales, String nomBrut, String prenomBrut,
                                    String nomComplet, String age, String lienParente,
                                    LocalDate dateNaissance, String dateNaissanceFr, String sexeDb,
                                    String sexeUi, String groupeSanguin, String contact,
                                    String allergies, String antecedents) {}

    public record DashboardStats(int rdvAvenir, String prochainRdvDetail,
                                 int totalVaccins, int rappelsVaccins, String prochainVaccinDetail,
                                 int montantFacturesAPayer, int nbFacturesAPayer,
                                 int nbMembresFamille, int nbDocuments, String medecinReferent) {}

    // -------------------------------------------------------------------------
    // LISTES COMMUNES (MEMBRES DU FOYER & MEDECINS VALIDES)
    // -------------------------------------------------------------------------

    private static String filtreClause(int idFamille, String alias) {
        return idFamille > 0 ? alias + ".id_famille = ?" : alias + ".id_membre = ?";
    }

    private static int cibleId(int idFamille, int idMembre) {
        return idFamille > 0 ? idFamille : idMembre;
    }

    public List<MembreChoix> listerMembresFamilleCombo(int idFamille) throws SQLException {
        return listerMembresFamilleCombo(idFamille, 0);
    }

    public List<MembreChoix> listerMembresFamilleCombo(int idFamille, int idMembre) throws SQLException {
        String sql = "SELECT id_membre, (prenom || ' ' || nom) AS nom_complet FROM membres_famille WHERE "
                + (idFamille > 0 ? "id_famille = ?" : "id_membre = ?")
                + " ORDER BY id_membre ASC";
        List<MembreChoix> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new MembreChoix(rs.getInt("id_membre"), rs.getString("nom_complet")));
                }
            }
        }
        return list;
    }

    public List<MedecinChoix> listerMedecinsValides() throws SQLException {
        String sql = """
                SELECT m.id_medecin, u.prenom, u.nom, m.specialite, m.clinique
                FROM medecins m
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE m.statut_validation = 'VALIDE'
                  AND u.statut = 'ACTIF'
                ORDER BY u.nom, u.prenom
                """;
        List<MedecinChoix> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String nom = "Dr. " + rs.getString("prenom") + " " + rs.getString("nom");
                String spec = rs.getString("specialite");
                String clin = rs.getString("clinique");
                list.add(new MedecinChoix(
                        rs.getInt("id_medecin"),
                        nom + " — " + spec,
                        nom,
                        spec,
                        clin
                ));
            }
        }
        return list;
    }

    // -------------------------------------------------------------------------
    // DASHBOARD PATIENT
    // -------------------------------------------------------------------------

    public DashboardStats chargerDashboardStats(int idFamille) throws SQLException {
        return chargerDashboardStats(idFamille, 0);
    }

    public DashboardStats chargerDashboardStats(int idFamille, int idMembre) throws SQLException {
        int rdvAvenir = 0;
        String prochainDetail = "Aucun rendez-vous prévu";
        int totalVaccins = 0;
        int rappelsVaccins = 0;
        String prochainVaccinDetail = "Carnet à jour";
        int montantAPayer = 0;
        int nbFacturesAPayer = 0;
        int nbMembres = 0;
        int nbDocuments = 0;
        String medecinReferent = null;
        int idCible = cibleId(idFamille, idMembre);
        String condMf = filtreClause(idFamille, "mf");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlRdv = """
                    SELECT COUNT(*) AS nb,
                           MIN(c.date_creneau) AS prochaine_date
                    FROM rendez_vous r
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    WHERE %s AND r.statut = 'CONFIRME'
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlRdv)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        rdvAvenir = rs.getInt("nb");
                        Date d = rs.getDate("prochaine_date");
                        if (d != null) {
                            prochainDetail = "Prochain le " + d.toLocalDate().format(DATE_FR);
                        }
                    }
                }
            }

            String sqlProchainRdv = """
                    SELECT ('Dr. ' || u.prenom || ' ' || u.nom) AS medecin, c.date_creneau, c.heure_debut
                    FROM rendez_vous r
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    JOIN medecins m ON c.id_medecin = m.id_medecin
                    JOIN utilisateurs u ON m.id_user = u.id_user
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    WHERE %s AND r.statut = 'CONFIRME'
                    ORDER BY c.date_creneau ASC, c.heure_debut ASC
                    LIMIT 1
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlProchainRdv)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        prochainDetail = rs.getString("medecin")
                                + " · " + rs.getDate("date_creneau").toLocalDate().format(DATE_FR)
                                + " à " + rs.getTime("heure_debut").toLocalTime().format(HEURE_FR);
                    }
                }
            }

            String sqlVac = """
                    SELECT COUNT(*) AS total,
                           COUNT(*) FILTER (WHERE v.statut <> 'A_JOUR') AS rappels
                    FROM vaccinations v
                    JOIN membres_famille mf ON v.id_membre = mf.id_membre
                    WHERE %s
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlVac)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalVaccins = rs.getInt("total");
                        rappelsVaccins = rs.getInt("rappels");
                    }
                }
            }

            String sqlProchainVac = """
                    SELECT mf.prenom, v.nom_vaccin, v.date_prochain_rappel
                    FROM vaccinations v
                    JOIN membres_famille mf ON v.id_membre = mf.id_membre
                    WHERE %s AND v.statut <> 'A_JOUR'
                    ORDER BY v.date_prochain_rappel ASC NULLS LAST
                    LIMIT 1
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlProchainVac)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Date rap = rs.getDate("date_prochain_rappel");
                        prochainVaccinDetail = rs.getString("prenom") + " · " + rs.getString("nom_vaccin")
                                + (rap != null ? " (" + rap.toLocalDate().format(DATE_FR) + ")" : "");
                    }
                }
            }

            String sqlFac = """
                    SELECT COUNT(*) AS nb, COALESCE(SUM(f.montant), 0) AS total
                    FROM factures f
                    JOIN rendez_vous r ON f.id_rdv = r.id_rdv
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    WHERE %s AND f.statut_paiement = 'A_PAYER'
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlFac)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        nbFacturesAPayer = rs.getInt("nb");
                        montantAPayer = rs.getBigDecimal("total").intValue();
                    }
                }
            }

            String sqlNbMembres = "SELECT COUNT(*) FROM membres_famille mf WHERE " + condMf;
            try (PreparedStatement ps = conn.prepareStatement(sqlNbMembres)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        nbMembres = rs.getInt(1);
                    }
                }
            }

            String condDoc = idFamille > 0 ? "id_famille = ?" : "id_membre = ?";
            String sqlDocs = """
                    SELECT (
                        (SELECT COUNT(*) FROM documents_medicaux WHERE %s) +
                        (SELECT COUNT(*) FROM rendez_vous r JOIN membres_famille mf ON r.id_membre = mf.id_membre WHERE %s AND (r.statut = 'TERMINE' OR (r.statut <> 'ANNULE' AND NULLIF(TRIM(r.notes_medicales), '') IS NOT NULL)))
                    ) AS total_docs
                    """.formatted(condDoc, condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlDocs)) {
                ps.setInt(1, idCible);
                ps.setInt(2, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        nbDocuments = rs.getInt("total_docs");
                    }
                }
            }

            String sqlRef = idFamille > 0
                    ? """
                      SELECT ('Dr. ' || um.prenom || ' ' || um.nom) AS medecin_ref
                      FROM familles f
                      JOIN medecins m ON f.id_medecin_referent = m.id_medecin
                      JOIN utilisateurs um ON m.id_user = um.id_user
                      WHERE f.id_famille = ?
                      """
                    : """
                      SELECT ('Dr. ' || um.prenom || ' ' || um.nom) AS medecin_ref
                      FROM membres_famille mf
                      JOIN medecins m ON mf.id_medecin_referent = m.id_medecin
                      JOIN utilisateurs um ON m.id_user = um.id_user
                      WHERE mf.id_membre = ?
                      """;
            try (PreparedStatement ps = conn.prepareStatement(sqlRef)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        medecinReferent = rs.getString("medecin_ref");
                    }
                }
            }
        }
        return new DashboardStats(rdvAvenir, prochainDetail, totalVaccins, rappelsVaccins, prochainVaccinDetail,
                montantAPayer, nbFacturesAPayer, nbMembres, nbDocuments, medecinReferent);
    }

    public List<NotificationItem> listerNotificationsPatient(int idFamille) throws SQLException {
        return listerNotificationsPatient(idFamille, 0);
    }

    public List<NotificationItem> listerNotificationsPatient(int idFamille, int idMembre) throws SQLException {
        List<NotificationItem> notifs = new ArrayList<>();
        int idCible = cibleId(idFamille, idMembre);
        String condMf = filtreClause(idFamille, "mf");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlRdv = """
                    SELECT ('Dr. ' || u.prenom || ' ' || u.nom) AS medecin,
                           mf.prenom AS patient,
                           c.date_creneau,
                           c.heure_debut
                    FROM rendez_vous r
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    JOIN medecins m ON c.id_medecin = m.id_medecin
                    JOIN utilisateurs u ON m.id_user = u.id_user
                    WHERE %s AND r.statut = 'CONFIRME'
                    ORDER BY c.date_creneau ASC, c.heure_debut ASC
                    LIMIT 3
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlRdv)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String horo = rs.getDate("date_creneau").toLocalDate().format(DATE_FR)
                                + " à " + rs.getTime("heure_debut").toLocalTime().format(HEURE_FR);
                        notifs.add(new NotificationItem(
                                "#2563EB",
                                "Rendez-vous confirmé",
                                rs.getString("patient") + " · " + rs.getString("medecin"),
                                horo,
                                "/fxml/patient_rendezvous.fxml",
                                "Rendez-vous",
                                1
                        ));
                    }
                }
            }

            String sqlVac = """
                    SELECT mf.prenom, v.nom_vaccin, v.date_prochain_rappel
                    FROM vaccinations v
                    JOIN membres_famille mf ON v.id_membre = mf.id_membre
                    WHERE %s AND v.statut <> 'A_JOUR'
                    ORDER BY v.date_prochain_rappel ASC NULLS LAST
                    LIMIT 2
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlVac)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Date rap = rs.getDate("date_prochain_rappel");
                        notifs.add(new NotificationItem(
                                "#D97706",
                                "Rappel de vaccination",
                                rs.getString("prenom") + " · " + rs.getString("nom_vaccin"),
                                rap != null ? "Échéance : " + rap.toLocalDate().format(DATE_FR) : "Rappel prévu",
                                "/fxml/patient_vaccinations.fxml",
                                "Carnets de vaccination",
                                4
                        ));
                    }
                }
            }

            String sqlOrd = """
                    SELECT ('Dr. ' || u.prenom || ' ' || u.nom) AS medecin,
                           mf.prenom AS patient,
                           c.date_creneau
                    FROM rendez_vous r
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    JOIN medecins m ON c.id_medecin = m.id_medecin
                    JOIN utilisateurs u ON m.id_user = u.id_user
                    WHERE %s
                      AND r.statut <> 'ANNULE'
                      AND NULLIF(TRIM(r.notes_medicales), '') IS NOT NULL
                    ORDER BY c.date_creneau DESC, r.id_rdv DESC
                    LIMIT 4
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlOrd)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        notifs.add(new NotificationItem(
                                "#15803D",
                                "Ordonnance disponible",
                                rs.getString("patient") + " · " + rs.getString("medecin"),
                                "Émise le " + rs.getDate("date_creneau").toLocalDate().format(DATE_FR),
                                "/fxml/patient_documents.fxml",
                                "Mes Documents",
                                5
                        ));
                    }
                }
            }

            String sqlFac = """
                    SELECT f.numero_facture, f.montant
                    FROM factures f
                    JOIN rendez_vous r ON f.id_rdv = r.id_rdv
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    WHERE %s AND f.statut_paiement = 'A_PAYER'
                    ORDER BY f.id_facture DESC
                    LIMIT 2
                    """.formatted(condMf);
            try (PreparedStatement ps = conn.prepareStatement(sqlFac)) {
                ps.setInt(1, idCible);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        notifs.add(new NotificationItem(
                                "#DC2626",
                                "Facture à régler",
                                rs.getString("numero_facture") + " · " + rs.getBigDecimal("montant").intValue() + " FCFA",
                                "En attente de règlement",
                                "/fxml/patient_factures.fxml",
                                "Mes Factures",
                                6
                        ));
                    }
                }
            }
        }
        return notifs;
    }

    public List<RendezVousItem> listerRdvDashboard(int idFamille) throws SQLException {
        return listerRdvDashboard(idFamille, 0);
    }

    public List<RendezVousItem> listerRdvDashboard(int idFamille, int idMembre) throws SQLException {
        String sql = """
                SELECT (mf.prenom || ' ' || mf.nom) AS patient,
                       ('Dr. ' || u.prenom || ' ' || u.nom) AS medecin,
                       m.specialite,
                       c.date_creneau,
                       c.heure_debut,
                       c.clinique,
                       r.statut
                FROM rendez_vous r
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN medecins m ON c.id_medecin = m.id_medecin
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE %s
                ORDER BY c.date_creneau DESC, c.heure_debut DESC
                """.formatted(filtreClause(idFamille, "mf"));
        List<RendezVousItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String statutUi = switch (rs.getString("statut")) {
                        case "CONFIRME" -> "Confirmé";
                        case "TERMINE" -> "Terminé";
                        default -> "Annulé";
                    };
                    list.add(new RendezVousItem(
                            rs.getString("patient"),
                            rs.getString("medecin"),
                            rs.getString("specialite"),
                            rs.getDate("date_creneau").toLocalDate().format(DATE_FR),
                            rs.getTime("heure_debut").toLocalTime().format(HEURE_FR),
                            rs.getString("clinique"),
                            statutUi
                    ));
                }
            }
        }
        return list;
    }

    // -------------------------------------------------------------------------
    // RENDEZ-VOUS PATIENT
    // -------------------------------------------------------------------------

    public List<RdvPatientItem> listerRendezVousFamille(int idFamille) throws SQLException {
        return listerRendezVousFamille(idFamille, 0);
    }

    public List<RdvPatientItem> listerRendezVousFamille(int idFamille, int idMembre) throws SQLException {
        String sql = """
                SELECT r.id_rdv,
                       c.date_creneau,
                       c.heure_debut,
                       (mf.prenom || ' ' || mf.nom) AS membre,
                       ('Dr. ' || u.prenom || ' ' || u.nom) AS medecin,
                       m.specialite,
                       c.clinique,
                       r.statut,
                       r.motif
                FROM rendez_vous r
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN medecins m ON c.id_medecin = m.id_medecin
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE %s
                ORDER BY c.date_creneau DESC, c.heure_debut DESC
                """.formatted(filtreClause(idFamille, "mf"));
        List<RdvPatientItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String dateHeure = rs.getDate("date_creneau").toLocalDate().format(DATE_FR)
                            + " · " + rs.getTime("heure_debut").toLocalTime().format(HEURE_FR);
                    String statutUi = switch (rs.getString("statut")) {
                        case "CONFIRME" -> "À venir";
                        case "TERMINE" -> "Terminé";
                        default -> "Annulé";
                    };
                    list.add(new RdvPatientItem(
                            rs.getInt("id_rdv"),
                            dateHeure,
                            rs.getString("membre"),
                            rs.getString("medecin"),
                            rs.getString("specialite"),
                            rs.getString("clinique"),
                            statutUi,
                            rs.getString("motif")
                    ));
                }
            }
        }
        return list;
    }

    public int reserverRendezVous(MedecinChoix medecin, int idMembre, LocalDate date,
                                  LocalTime heureDebut, String motif) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer idCreneau = null;
                String sqlChercher = """
                        SELECT id_creneau
                        FROM creneaux
                        WHERE id_medecin = ? AND date_creneau = ? AND heure_debut = ? AND statut = 'OUVERT'
                        LIMIT 1
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sqlChercher)) {
                    ps.setInt(1, medecin.idMedecin());
                    ps.setDate(2, Date.valueOf(date));
                    ps.setTime(3, Time.valueOf(heureDebut));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            idCreneau = rs.getInt(1);
                        }
                    }
                }

                if (idCreneau == null) {
                    try (CallableStatement csCreneau = conn.prepareCall("CALL sp_creer_creneau(?, ?, ?, ?, ?, ?)")) {
                        csCreneau.setInt(1, medecin.idMedecin());
                        csCreneau.setDate(2, Date.valueOf(date));
                        csCreneau.setTime(3, Time.valueOf(heureDebut));
                        csCreneau.setTime(4, Time.valueOf(heureDebut.plusMinutes(30)));
                        csCreneau.setString(5, medecin.clinique());
                        csCreneau.registerOutParameter(6, Types.INTEGER);
                        csCreneau.setNull(6, Types.INTEGER);
                        csCreneau.execute();
                        idCreneau = csCreneau.getInt(6);
                    }
                }

                int idRdv;
                try (CallableStatement csRdv = conn.prepareCall("CALL sp_reserver_rendez_vous(?, ?, ?, ?)")) {
                    csRdv.setInt(1, idCreneau);
                    csRdv.setInt(2, idMembre);
                    csRdv.setString(3, motif);
                    csRdv.registerOutParameter(4, Types.INTEGER);
                    csRdv.setNull(4, Types.INTEGER);
                    csRdv.execute();
                    idRdv = csRdv.getInt(4);
                }

                conn.commit();
                return idRdv;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void annulerRendezVous(int idRdv) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_annuler_rendez_vous(?)")) {
            cs.setInt(1, idRdv);
            cs.execute();
        }
    }

    // -------------------------------------------------------------------------
    // MA FAMILLE
    // -------------------------------------------------------------------------

    public MedecinChoix chargerMedecinReferent(int idFamille) throws SQLException {
        return chargerMedecinReferent(idFamille, 0);
    }

    public MedecinChoix chargerMedecinReferent(int idFamille, int idMembre) throws SQLException {
        String sql = idFamille > 0
                ? """
                  SELECT m.id_medecin, u.prenom, u.nom, m.specialite, m.clinique
                  FROM familles f
                  JOIN medecins m ON f.id_medecin_referent = m.id_medecin
                  JOIN utilisateurs u ON m.id_user = u.id_user
                  WHERE f.id_famille = ?
                  """
                : """
                  SELECT m.id_medecin, u.prenom, u.nom, m.specialite, m.clinique
                  FROM membres_famille mf
                  JOIN medecins m ON mf.id_medecin_referent = m.id_medecin
                  JOIN utilisateurs u ON m.id_user = u.id_user
                  WHERE mf.id_membre = ?
                  """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String nom = "Dr. " + rs.getString("prenom") + " " + rs.getString("nom");
                    String spec = rs.getString("specialite");
                    return new MedecinChoix(rs.getInt("id_medecin"), nom + " — " + spec, nom, spec, rs.getString("clinique"));
                }
            }
        }
        return null;
    }

    public void affecterMedecinReferent(int idFamille, int idMedecin) throws SQLException {
        affecterMedecinReferent(idFamille, 0, idMedecin);
    }

    public void affecterMedecinReferent(int idFamille, int idMembre, int idMedecin) throws SQLException {
        String proc = idFamille > 0
                ? "CALL sp_affecter_medecin_referent(?, ?)"
                : "CALL sp_affecter_medecin_referent_patient(?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall(proc)) {
            cs.setInt(1, cibleId(idFamille, idMembre));
            cs.setInt(2, idMedecin);
            cs.execute();
        }
    }

    public List<MembreFamilleData> listerMembresFamille(int idFamille) throws SQLException {
        return listerMembresFamille(idFamille, 0);
    }

    public List<MembreFamilleData> listerMembresFamille(int idFamille, int idMembre) throws SQLException {
        String sql = """
                SELECT mf.id_membre, mf.nom, mf.prenom, mf.date_naissance, mf.sexe,
                       COALESCE(mf.groupe_sanguin, 'O+') AS groupe_sanguin,
                       mf.lien_parente,
                       COALESCE(mf.allergies, 'Aucune') AS allergies,
                       COALESCE(mf.antecedents, 'RAS') AS antecedents,
                       COALESCE(u.telephone, '+225 00 00 00 00 00') AS telephone
                FROM membres_famille mf
                LEFT JOIN familles f ON mf.id_famille = f.id_famille
                LEFT JOIN utilisateurs u ON COALESCE(mf.id_user, f.id_chef_famille) = u.id_user
                WHERE %s
                ORDER BY mf.id_membre ASC
                """.formatted(filtreClause(idFamille, "mf"));
        List<MembreFamilleData> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String prenom = rs.getString("prenom");
                    String nom = rs.getString("nom");
                    String nomComplet = (prenom + " " + nom).trim();
                    String init = ((prenom.isEmpty() ? "" : "" + prenom.charAt(0))
                            + (nom.isEmpty() ? "" : "" + nom.charAt(0))).toUpperCase();

                    LocalDate dn = rs.getDate("date_naissance").toLocalDate();
                    int ans = Math.max(0, Period.between(dn, LocalDate.now()).getYears());
                    String ageStr = ans + (ans > 1 ? " ans" : " an");
                    String sexeDb = rs.getString("sexe");
                    String sexeUi = "F".equalsIgnoreCase(sexeDb) ? "Féminin" : "Masculin";
                    String lien = rs.getString("lien_parente");
                    String contact = ("Chef de famille".equalsIgnoreCase(lien) || "Patient individuel".equalsIgnoreCase(lien))
                            ? rs.getString("telephone")
                            : "Rattaché au responsable familial (" + rs.getString("telephone") + ")";

                    list.add(new MembreFamilleData(
                            rs.getInt("id_membre"),
                            init,
                            nom,
                            prenom,
                            nomComplet,
                            ageStr,
                            lien,
                            dn,
                            dn.format(DATE_FR),
                            sexeDb,
                            sexeUi,
                            rs.getString("groupe_sanguin"),
                            contact,
                            rs.getString("allergies"),
                            rs.getString("antecedents")
                    ));
                }
            }
        }
        return list;
    }

    public int ajouterMembreFamille(int idFamille, String nomComplet, LocalDate dateNaissance,
                                    String sexeUi, String groupeSanguin, String lienParente) throws SQLException {
        String[] parts = nomComplet.trim().split("\\s+", 2);
        String prenom = parts[0];
        String nom = parts.length > 1 ? parts[1] : parts[0];
        String sexeDb = (sexeUi != null && sexeUi.toUpperCase().startsWith("F")) ? "F" : "M";

        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_ajouter_membre_famille(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            cs.setInt(1, idFamille);
            cs.setString(2, nom);
            cs.setString(3, prenom);
            cs.setDate(4, Date.valueOf(dateNaissance));
            cs.setString(5, sexeDb);
            cs.setString(6, groupeSanguin);
            cs.setString(7, lienParente);
            cs.setString(8, "Aucune");
            cs.setString(9, "RAS");
            cs.registerOutParameter(10, Types.INTEGER);
            cs.setNull(10, Types.INTEGER);
            cs.execute();
            return cs.getInt(10);
        }
    }

    public void modifierMembreFamille(MembreFamilleData m, LocalDate nouvelleDob, String nouveauGroupe) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_modifier_membre_famille(?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            cs.setInt(1, m.idMembre());
            cs.setString(2, m.nomBrut());
            cs.setString(3, m.prenomBrut());
            cs.setDate(4, Date.valueOf(nouvelleDob));
            cs.setString(5, m.sexeDb());
            cs.setString(6, nouveauGroupe);
            cs.setString(7, m.lienParente());
            cs.setString(8, m.allergies());
            cs.setString(9, m.antecedents());
            cs.execute();
        }
    }

    public void supprimerMembreFamille(int idMembre) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM membres_famille WHERE id_membre = ?")) {
            ps.setInt(1, idMembre);
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // VACCINATIONS
    // -------------------------------------------------------------------------

    public List<VaccinItem> listerVaccinationsFamille(int idFamille) throws SQLException {
        return listerVaccinationsFamille(idFamille, 0);
    }

    public List<VaccinItem> listerVaccinationsFamille(int idFamille, int idMembre) throws SQLException {
        String sql = """
                SELECT v.id_vaccin,
                       (mf.prenom || ' ' || mf.nom) AS membre,
                       v.nom_vaccin,
                       v.dose,
                       v.date_administration,
                       v.date_prochain_rappel,
                       v.statut
                FROM vaccinations v
                JOIN membres_famille mf ON v.id_membre = mf.id_membre
                WHERE %s
                ORDER BY v.date_administration DESC, v.id_vaccin DESC
                """.formatted(filtreClause(idFamille, "mf"));
        List<VaccinItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date rappel = rs.getDate("date_prochain_rappel");
                    String rappelStr = (rappel != null) ? rappel.toLocalDate().format(DATE_FR) : "—";
                    String statutUi = "A_JOUR".equalsIgnoreCase(rs.getString("statut")) ? "À jour" : "Rappel prévu";
                    list.add(new VaccinItem(
                            rs.getInt("id_vaccin"),
                            rs.getString("membre"),
                            rs.getString("nom_vaccin"),
                            rs.getString("dose"),
                            rs.getDate("date_administration").toLocalDate().format(DATE_FR),
                            rappelStr,
                            statutUi
                    ));
                }
            }
        }
        return list;
    }

    public void ajouterVaccination(int idMembre, String nomVaccin, String dose) throws SQLException {
        String lot = "LOT-" + LocalDate.now().getYear() + "-" + (System.currentTimeMillis() % 1000);
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_ajouter_vaccination(?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            cs.setInt(1, idMembre);
            cs.setString(2, nomVaccin);
            cs.setString(3, dose);
            cs.setString(4, lot);
            cs.setDate(5, Date.valueOf(LocalDate.now()));
            cs.setNull(6, Types.DATE);
            cs.setString(7, "Centre médical KENEYA");
            cs.setString(8, "A_JOUR");
            cs.registerOutParameter(9, Types.INTEGER);
            cs.setNull(9, Types.INTEGER);
            cs.execute();
        }
    }

    public void marquerVaccinFait(int idVaccin) throws SQLException {
        String sql = """
                UPDATE vaccinations
                SET date_administration = CURRENT_DATE,
                    date_prochain_rappel = NULL,
                    statut = 'A_JOUR'
                WHERE id_vaccin = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idVaccin);
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // FACTURES PATIENT
    // -------------------------------------------------------------------------

    public List<FacturePatientItem> listerFacturesFamille(int idFamille) throws SQLException {
        return listerFacturesFamille(idFamille, 0);
    }

    public List<FacturePatientItem> listerFacturesFamille(int idFamille, int idMembre) throws SQLException {
        String sql = """
                SELECT f.id_facture,
                       f.numero_facture,
                       c.date_creneau,
                       (mf.prenom || ' ' || mf.nom) AS membre,
                       ('Dr. ' || u.prenom || ' ' || u.nom) AS praticien,
                       r.motif,
                       f.montant,
                       f.statut_paiement
                FROM factures f
                JOIN rendez_vous r ON f.id_rdv = r.id_rdv
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN medecins m ON c.id_medecin = m.id_medecin
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE %s
                  AND f.statut_paiement <> 'ANNULEE'
                ORDER BY f.id_facture DESC
                """.formatted(filtreClause(idFamille, "mf"));
        List<FacturePatientItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String statutUi = "PAYEE".equalsIgnoreCase(rs.getString("statut_paiement")) ? "Payée" : "À payer";
                    list.add(new FacturePatientItem(
                            rs.getInt("id_facture"),
                            rs.getString("numero_facture"),
                            rs.getDate("date_creneau").toLocalDate().format(DATE_FR),
                            rs.getString("membre"),
                            rs.getString("praticien"),
                            rs.getString("motif"),
                            rs.getBigDecimal("montant").intValue(),
                            statutUi
                    ));
                }
            }
        }
        return list;
    }

    public void payerFacture(int idFacture, String modePaiement) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_payer_facture(?, ?)")) {
            cs.setInt(1, idFacture);
            cs.setString(2, modePaiement);
            cs.execute();
        }
    }

    // -------------------------------------------------------------------------
    // DOSSIERS MEDICAUX (CONSULTATIONS TERMINEES DU FOYER)
    // -------------------------------------------------------------------------

    public List<DocumentMedicalItem> listerDossiersFamille(int idFamille) throws SQLException {
        return listerDossiersFamille(idFamille, 0);
    }

    public List<DocumentMedicalItem> listerDossiersFamille(int idFamille, int idMembre) throws SQLException {
        String sql = """
                SELECT c.date_creneau,
                       (mf.prenom || ' ' || mf.nom) AS membre,
                       COALESCE(NULLIF(r.diagnostic, ''), r.motif) AS titre,
                       ('Dr. ' || u.prenom || ' ' || u.nom) AS medecin,
                       COALESCE(NULLIF(r.notes_medicales, ''), r.motif) AS contenu
                FROM rendez_vous r
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN medecins m ON c.id_medecin = m.id_medecin
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE %s
                  AND (r.statut = 'TERMINE' OR (r.statut <> 'ANNULE' AND NULLIF(TRIM(r.notes_medicales), '') IS NOT NULL))
                ORDER BY c.date_creneau DESC, r.id_rdv DESC
                """.formatted(filtreClause(idFamille, "mf"));
        List<DocumentMedicalItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cibleId(idFamille, idMembre));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String titre = rs.getString("titre");
                    String contenu = rs.getString("contenu");
                    String cLow = (contenu == null ? "" : contenu).toLowerCase();
                    String tLow = (titre == null ? "" : titre).toLowerCase();
                    String type = cLow.contains("bilan")
                            ? "Bilan sanguin"
                            : ((tLow.contains("ordonnance") || cLow.contains("mg") || cLow.contains("ml")
                                    || cLow.contains("sirop") || cLow.contains("comprim")
                                    || cLow.contains("recommandations"))
                                ? "Ordonnance"
                                : "Compte-rendu");
                    list.add(new DocumentMedicalItem(
                            rs.getDate("date_creneau").toLocalDate().format(DATE_FR),
                            rs.getString("membre"),
                            titre,
                            type,
                            rs.getString("medecin"),
                            contenu
                    ));
                }
            }
        }
        return list;
    }

    public void ajouterCompteRenduDossier(int idFamille, int idMembre, String titre, String type, String nomMedecin) throws SQLException {
        List<MedecinChoix> medecins = listerMedecinsValides();
        if (medecins.isEmpty()) {
            throw new SQLException("Aucun médecin validé disponible pour rattacher ce document.");
        }
        MedecinChoix cible = medecins.stream()
                .filter(m -> nomMedecin != null && m.nomComplet().equalsIgnoreCase(nomMedecin.trim()))
                .findFirst()
                .orElse(medecins.get(0));

        int idRdv = reserverRendezVous(cible, idMembre, LocalDate.now(), LocalTime.now().withSecond(0).withNano(0), titre);
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE rendez_vous SET diagnostic = ?, notes_medicales = ?, statut = 'TERMINE' WHERE id_rdv = ?")) {
            ps.setString(1, titre);
            ps.setString(2, type + " — " + titre);
            ps.setInt(3, idRdv);
            ps.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // DOCUMENTS MEDICAUX (COFFRE-FORT)
    // -------------------------------------------------------------------------

    public List<DocumentItem> listerDocumentsFamille(int idFamille) throws SQLException {
        return listerDocumentsFamille(idFamille, 0);
    }

    public List<DocumentItem> listerDocumentsFamille(int idFamille, int idMembre) throws SQLException {
        String condDoc = idFamille > 0 ? "d.id_famille = ?" : "d.id_membre = ?";
        String condMf = filtreClause(idFamille, "mf");
        int idCible = cibleId(idFamille, idMembre);
        String sql = """
                SELECT d.nom_document,
                       (mf.prenom || ' ' || mf.nom) AS membre,
                       d.type_document,
                       d.date_ajout,
                       d.auteur,
                       d.contenu_apercu,
                       d.chemin_local
                FROM documents_medicaux d
                JOIN membres_famille mf ON d.id_membre = mf.id_membre
                WHERE %s

                UNION ALL

                SELECT ('Ordonnance_' || REPLACE(mf.prenom, ' ', '_') || '_' || TO_CHAR(c.date_creneau, 'DDMMYY') || '.pdf') AS nom_document,
                       (mf.prenom || ' ' || mf.nom) AS membre,
                       'Ordonnance' AS type_document,
                       c.date_creneau AS date_ajout,
                       ('Dr. ' || u.prenom || ' ' || u.nom) AS auteur,
                       COALESCE(NULLIF(r.notes_medicales, ''), COALESCE(r.diagnostic, r.motif)) AS contenu_apercu,
                       NULL AS chemin_local
                FROM rendez_vous r
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN medecins m ON c.id_medecin = m.id_medecin
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE %s
                  AND (r.statut = 'TERMINE' OR (r.statut <> 'ANNULE' AND NULLIF(TRIM(r.notes_medicales), '') IS NOT NULL))

                ORDER BY date_ajout DESC
                """.formatted(condDoc, condMf);
        List<DocumentItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCible);
            ps.setInt(2, idCible);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String chemin = rs.getString("chemin_local");
                    File fichier = (chemin != null && !chemin.isBlank()) ? new File(chemin) : null;
                    list.add(new DocumentItem(
                            rs.getString("nom_document"),
                            rs.getString("membre"),
                            rs.getString("type_document"),
                            rs.getDate("date_ajout").toLocalDate().format(DATE_FR),
                            rs.getString("auteur"),
                            rs.getString("contenu_apercu"),
                            fichier
                    ));
                }
            }
        }
        return list;
    }

    public void ajouterDocumentMedical(int idFamille, int idMembre, String nomDocument, String typeDocument,
                                       String auteur, String contenuApercu, String cheminLocal) throws SQLException {
        String sql = """
                INSERT INTO documents_medicaux (id_famille, id_membre, nom_document, type_document, auteur, contenu_apercu, chemin_local)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idFamille > 0) {
                ps.setInt(1, idFamille);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setInt(2, idMembre);
            ps.setString(3, nomDocument);
            ps.setString(4, typeDocument);
            ps.setString(5, auteur);
            ps.setString(6, contenuApercu);
            if (cheminLocal != null && !cheminLocal.isBlank()) ps.setString(7, cheminLocal);
            else ps.setNull(7, Types.VARCHAR);
            ps.executeUpdate();
        }
    }
}
