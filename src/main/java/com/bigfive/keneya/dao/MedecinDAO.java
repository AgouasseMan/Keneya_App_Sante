package com.bigfive.keneya.dao;

import com.bigfive.keneya.config.DatabaseConnection;
import com.bigfive.keneya.controller.MedecinConsultationsController.ConsultationItem;
import com.bigfive.keneya.controller.MedecinDashboardController.ConsultationJourItem;
import com.bigfive.keneya.controller.MedecinFacturationController.FactureMedecinItem;
import com.bigfive.keneya.controller.MedecinPatientsController.PatientMedecinItem;
import com.bigfive.keneya.controller.MedecinPlanningController.RdvPlanningItem;
import com.bigfive.keneya.util.NotificationItem;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Couche d'accès aux données PostgreSQL pour l'espace Médecin.
 */
public class MedecinDAO {

    private static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE_FR = DateTimeFormatter.ofPattern("HH'h'mm");

    public record PatientChoix(int idMembre, int idFamille, String nomComplet) {
        @Override
        public String toString() {
            return nomComplet;
        }
    }

    public record ConsultationChoix(int idRdv, String libelle) {
        @Override
        public String toString() {
            return libelle;
        }
    }

    public record ProfilMedecin(int idMedecin, int idUser, String nomComplet, String numeroOrdre,
                                String specialite, String clinique, String ville,
                                String email, String telephone) {
    }

    public record MedecinDashboardStats(int rdvAujourdhui, String clinique,
                                        int rdvConfirmes, String prochainPatient,
                                        int nbPatientsSuivis, int consultationsTerminees) {
    }

    // -------------------------------------------------------------------------
    // PROFIL MEDECIN & LISTE DES PATIENTS POUR COMBOBOX
    // -------------------------------------------------------------------------

    public ProfilMedecin chargerProfilMedecin(int idMedecin) throws SQLException {
        if (idMedecin <= 0) return null;
        String sql = """
                SELECT m.id_medecin, u.id_user, u.nom, u.prenom, m.numero_ordre,
                       m.specialite, m.clinique, m.ville, u.email, u.telephone
                FROM medecins m
                JOIN utilisateurs u ON m.id_user = u.id_user
                WHERE m.id_medecin = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String nom = "Dr. " + rs.getString("prenom") + " " + rs.getString("nom");
                    return new ProfilMedecin(
                            rs.getInt("id_medecin"),
                            rs.getInt("id_user"),
                            nom.trim(),
                            rs.getString("numero_ordre"),
                            rs.getString("specialite"),
                            rs.getString("clinique"),
                            rs.getString("ville"),
                            rs.getString("email"),
                            rs.getString("telephone")
                    );
                }
            }
        }
        return null;
    }

    public void mettreAJourProfilMedecin(int idMedecin, String nomComplet, String specialite,
                                         String clinique, String email, String telephone) throws SQLException {
        ProfilMedecin actuel = chargerProfilMedecin(idMedecin);
        if (actuel == null) return;

        String clean = nomComplet == null ? "" : nomComplet.replace("Dr.", "").trim();
        String[] parts = clean.isEmpty() ? new String[]{"Médecin", "KENEYA"} : clean.split("\\s+", 2);
        String prenom = parts[0];
        String nom = parts.length > 1 ? parts[1] : parts[0];

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psU = conn.prepareStatement(
                        "UPDATE utilisateurs SET nom = ?, prenom = ?, email = ?, telephone = ? WHERE id_user = ?")) {
                    psU.setString(1, nom);
                    psU.setString(2, prenom);
                    psU.setString(3, email.trim());
                    psU.setString(4, telephone.trim());
                    psU.setInt(5, actuel.idUser());
                    psU.executeUpdate();
                }
                try (PreparedStatement psM = conn.prepareStatement(
                        "UPDATE medecins SET specialite = ?, clinique = ? WHERE id_medecin = ?")) {
                    psM.setString(1, specialite.trim());
                    psM.setString(2, clinique.trim());
                    psM.setInt(3, idMedecin);
                    psM.executeUpdate();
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

    public List<PatientChoix> listerTousLesMembresPourCombo() throws SQLException {
        String sql = """
                SELECT mf.id_membre, mf.id_famille, (mf.prenom || ' ' || mf.nom) AS nom_complet
                FROM membres_famille mf
                ORDER BY mf.prenom, mf.nom
                """;
        List<PatientChoix> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new PatientChoix(
                        rs.getInt("id_membre"),
                        rs.getObject("id_famille") != null ? rs.getInt("id_famille") : 0,
                        rs.getString("nom_complet")
                ));
            }
        }
        return list;
    }

    // -------------------------------------------------------------------------
    // DASHBOARD MEDECIN
    // -------------------------------------------------------------------------

    public MedecinDashboardStats chargerDashboardStats(int idMedecin) throws SQLException {
        int rdvAujourdhui = 0;
        String clinique = "—";
        int rdvConfirmes = 0;
        String prochainPatient = "Aucun patient en attente";
        int nbPatientsSuivis = 0;
        int consultationsTerminees = 0;

        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT clinique FROM medecins WHERE id_medecin = ?")) {
                ps.setInt(1, idMedecin);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getString(1) != null && !rs.getString(1).isBlank()) {
                        clinique = rs.getString(1);
                    }
                }
            }

            String sqlRdv = """
                    SELECT COUNT(*) FILTER (WHERE r.statut IN ('CONFIRME', 'TERMINE') AND c.date_creneau = CURRENT_DATE) AS rdv_auj,
                           COUNT(*) FILTER (WHERE r.statut = 'CONFIRME') AS rdv_confirmes,
                           COUNT(*) FILTER (WHERE r.statut = 'TERMINE') AS rdv_termines
                    FROM rendez_vous r
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    WHERE c.id_medecin = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sqlRdv)) {
                ps.setInt(1, idMedecin);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        rdvAujourdhui = rs.getInt("rdv_auj");
                        rdvConfirmes = rs.getInt("rdv_confirmes");
                        consultationsTerminees = rs.getInt("rdv_termines");
                    }
                }
            }

            String sqlProchain = """
                    SELECT (mf.prenom || ' ' || mf.nom) AS patient, c.date_creneau, c.heure_debut
                    FROM rendez_vous r
                    JOIN creneaux c ON r.id_creneau = c.id_creneau
                    JOIN membres_famille mf ON r.id_membre = mf.id_membre
                    WHERE c.id_medecin = ? AND r.statut = 'CONFIRME'
                    ORDER BY c.date_creneau ASC, c.heure_debut ASC
                    LIMIT 1
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sqlProchain)) {
                ps.setInt(1, idMedecin);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        LocalDate d = rs.getDate("date_creneau").toLocalDate();
                        LocalTime h = rs.getTime("heure_debut").toLocalTime();
                        prochainPatient = "Prochain : " + rs.getString("patient") + " (" + d.format(DATE_FR) + " · " + h.format(HEURE_FR) + ")";
                    }
                }
            }

            String sqlPat = """
                    SELECT COUNT(DISTINCT mf.id_membre) AS nb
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
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sqlPat)) {
                ps.setInt(1, idMedecin);
                ps.setInt(2, idMedecin);
                ps.setInt(3, idMedecin);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        nbPatientsSuivis = rs.getInt("nb");
                    }
                }
            }
        }
        return new MedecinDashboardStats(rdvAujourdhui, clinique, rdvConfirmes, prochainPatient, nbPatientsSuivis, consultationsTerminees);
    }

    public List<NotificationItem> listerNotificationsMedecin(int idMedecin) throws SQLException {
        List<NotificationItem> notifs = new ArrayList<>();
        String sql = """
                SELECT (mf.prenom || ' ' || mf.nom) AS patient,
                       r.motif,
                       c.date_creneau,
                       c.heure_debut
                FROM rendez_vous r
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                WHERE c.id_medecin = ? AND r.statut = 'CONFIRME'
                ORDER BY c.date_creneau ASC, c.heure_debut ASC
                LIMIT 5
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String dateTxt = rs.getDate("date_creneau").toLocalDate().format(DATE_FR)
                            + " à " + rs.getTime("heure_debut").toLocalTime().format(HEURE_FR);
                    notifs.add(new NotificationItem(
                            "#2563EB",
                            "Consultation confirmée",
                            rs.getString("patient") + " · " + rs.getString("motif"),
                            dateTxt,
                            "/fxml/medecin_planning.fxml",
                            "Mon Planning",
                            1
                    ));
                }
            }
        }
        return notifs;
    }

    public List<ConsultationJourItem> listerConsultationsDashboard(int idMedecin) throws SQLException {
        String sql = """
                SELECT c.heure_debut,
                       (mf.prenom || ' ' || mf.nom) AS patient,
                       EXTRACT(YEAR FROM AGE(CURRENT_DATE, mf.date_naissance))::INT AS age_ans,
                       r.motif,
                       c.clinique,
                       r.statut
                FROM rendez_vous r
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                WHERE c.id_medecin = ?
                  AND r.statut IN ('CONFIRME', 'TERMINE')
                ORDER BY CASE WHEN r.statut = 'CONFIRME' THEN 0 ELSE 1 END,
                         c.date_creneau ASC, c.heure_debut ASC
                """;
        List<ConsultationJourItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalTime h = rs.getTime("heure_debut").toLocalTime();
                    int age = Math.max(0, rs.getInt("age_ans"));
                    String statutUi = "TERMINE".equalsIgnoreCase(rs.getString("statut")) ? "Terminé" : "Confirmé";
                    list.add(new ConsultationJourItem(
                            h.format(HEURE_FR),
                            rs.getString("patient"),
                            age + " ans",
                            rs.getString("motif"),
                            rs.getString("clinique"),
                            statutUi
                    ));
                }
            }
        }
        return list;
    }

    // -------------------------------------------------------------------------
    // PLANNING MEDECIN
    // -------------------------------------------------------------------------

    public List<RdvPlanningItem> listerPlanning(int idMedecin) throws SQLException {
        String sql = """
                SELECT r.id_rdv,
                       c.date_creneau,
                       c.heure_debut,
                       (mf.prenom || ' ' || mf.nom) AS patient,
                       r.motif,
                       r.statut
                FROM rendez_vous r
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                WHERE c.id_medecin = ?
                ORDER BY c.date_creneau DESC, c.heure_debut DESC
                """;
        List<RdvPlanningItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate date = rs.getDate("date_creneau").toLocalDate();
                    LocalTime heure = rs.getTime("heure_debut").toLocalTime();
                    String dateHeure = date.format(DATE_FR) + " · " + heure.format(HEURE_FR);
                    list.add(new RdvPlanningItem(
                            rs.getInt("id_rdv"),
                            dateHeure,
                            rs.getString("patient"),
                            "Consultation",
                            rs.getString("motif"),
                            versStatutRdvUi(rs.getString("statut"))
                    ));
                }
            }
        }
        return list;
    }

    public int planifierRendezVous(int idMedecin, int idMembre, LocalDate date, LocalTime heureDebut, String motif) throws SQLException {
        ProfilMedecin profil = chargerProfilMedecin(idMedecin);
        String clinique = (profil != null && profil.clinique() != null) ? profil.clinique() : "Polyclinique PISAM Cocody";
        LocalTime heureFin = heureDebut.plusMinutes(30);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idCreneau;
                try (CallableStatement csCreneau = conn.prepareCall("CALL sp_creer_creneau(?, ?, ?, ?, ?, ?)")) {
                    csCreneau.setInt(1, idMedecin);
                    csCreneau.setDate(2, Date.valueOf(date));
                    csCreneau.setTime(3, Time.valueOf(heureDebut));
                    csCreneau.setTime(4, Time.valueOf(heureFin));
                    csCreneau.setString(5, clinique);
                    csCreneau.registerOutParameter(6, Types.INTEGER);
                    csCreneau.setNull(6, Types.INTEGER);
                    csCreneau.execute();
                    idCreneau = csCreneau.getInt(6);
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

    public void cloturerRendezVous(int idRdv, String diagnostic, String notesMedicales, double montant) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_terminer_consultation_et_facturer(?, ?, ?, ?, ?)")) {
            cs.setInt(1, idRdv);
            cs.setString(2, diagnostic);
            cs.setString(3, notesMedicales);
            cs.setBigDecimal(4, BigDecimal.valueOf(montant));
            cs.registerOutParameter(5, Types.INTEGER);
            cs.setNull(5, Types.INTEGER);
            cs.execute();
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
    // CONSULTATIONS & ORDONNANCES
    // -------------------------------------------------------------------------

    public List<ConsultationItem> listerConsultations(int idMedecin) throws SQLException {
        String sql = """
                SELECT r.id_rdv,
                       c.date_creneau,
                       (mf.prenom || ' ' || mf.nom) AS patient,
                       COALESCE(NULLIF(r.diagnostic, ''), r.motif) AS diagnostic,
                       COALESCE(NULLIF(r.notes_medicales, ''), '') AS notes
                FROM rendez_vous r
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                WHERE c.id_medecin = ?
                  AND r.statut = 'TERMINE'
                ORDER BY c.date_creneau DESC, c.heure_debut DESC
                """;
        List<ConsultationItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate date = rs.getDate("date_creneau").toLocalDate();
                    String notes = rs.getString("notes");
                    String prescription = (notes == null || notes.isBlank()) ? "—" : notes;
                    String controle = "—";
                    String constantes = "—";

                    if (notes != null && notes.contains(" | Constantes : ")) {
                        String[] splitC = notes.split(" \\| Constantes : ", 2);
                        prescription = splitC[0];
                        constantes = splitC[1];
                    }
                    if (constantes.contains(" | Contrôle : ")) {
                        String[] splitK = constantes.split(" \\| Contrôle : ", 2);
                        constantes = splitK[0];
                        controle = splitK[1];
                    }

                    list.add(new ConsultationItem(
                            date.format(DATE_FR),
                            rs.getString("patient"),
                            rs.getString("diagnostic"),
                            prescription,
                            controle,
                            constantes
                    ));
                }
            }
        }
        return list;
    }

    public void enregistrerConsultation(int idMedecin, int idMembre, String diagnostic,
                                        String ordonnance, String constantes, String controle) throws SQLException {
        Integer idRdv = trouverRdvConfirme(idMedecin, idMembre);
        if (idRdv == null) {
            idRdv = planifierRendezVous(idMedecin, idMembre, LocalDate.now(), LocalTime.now().withSecond(0).withNano(0), diagnostic);
        }
        String notesCombinees = ordonnance
                + " | Constantes : " + constantes
                + " | Contrôle : " + controle;
        cloturerRendezVous(idRdv, diagnostic, notesCombinees, 15000.0);
    }

    public List<ConsultationChoix> listerConsultationsPourOrdonnance(int idMedecin, int idMembre) throws SQLException {
        String sql = """
                SELECT r.id_rdv, c.date_creneau, r.motif, r.diagnostic
                FROM rendez_vous r
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                WHERE c.id_medecin = ?
                  AND r.id_membre = ?
                  AND r.statut IN ('CONFIRME', 'TERMINE')
                ORDER BY c.date_creneau DESC, c.heure_debut DESC
                """;
        List<ConsultationChoix> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            ps.setInt(2, idMembre);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate d = rs.getDate("date_creneau").toLocalDate();
                    String diag = rs.getString("diagnostic");
                    String motif = (diag != null && !diag.isBlank()) ? diag : rs.getString("motif");
                    list.add(new ConsultationChoix(rs.getInt("id_rdv"), d.format(DATE_FR) + " · " + motif));
                }
            }
        }
        return list;
    }

    public void sauvegarderOrdonnance(int idRdv, String texteOrdonnance) throws SQLException {
        String sql = "UPDATE rendez_vous SET notes_medicales = ? WHERE id_rdv = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, texteOrdonnance);
            ps.setInt(2, idRdv);
            ps.executeUpdate();
        }
    }

    public int sauvegarderOuCreerOrdonnance(int idMedecin, int idMembre, Integer idRdv, String texteOrdonnance) throws SQLException {
        if (idRdv != null && idRdv > 0) {
            String statutActuel = null;
            String diagnosticActuel = "Ordonnance médicale";
            String sqlInfo = "SELECT statut, COALESCE(NULLIF(diagnostic, ''), NULLIF(motif, ''), 'Ordonnance médicale') AS diag FROM rendez_vous WHERE id_rdv = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlInfo)) {
                ps.setInt(1, idRdv);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        statutActuel = rs.getString("statut");
                        diagnosticActuel = rs.getString("diag");
                    }
                }
            }
            if ("CONFIRME".equalsIgnoreCase(statutActuel)) {
                cloturerRendezVous(idRdv, diagnosticActuel, texteOrdonnance, 15000.0);
            } else {
                sauvegarderOrdonnance(idRdv, texteOrdonnance);
            }
            return idRdv;
        }
        int nouveauIdRdv = planifierRendezVous(idMedecin, idMembre, LocalDate.now(), LocalTime.now().withSecond(0).withNano(0), "Ordonnance médicale");
        cloturerRendezVous(nouveauIdRdv, "Ordonnance médicale", texteOrdonnance, 15000.0);
        return nouveauIdRdv;
    }

    // -------------------------------------------------------------------------
    // PATIENTS SUIVIS
    // -------------------------------------------------------------------------

    public List<PatientMedecinItem> listerPatientsSuivis(int idMedecin) throws SQLException {
        String sql = """
                SELECT mf.id_membre,
                       mf.nom,
                       mf.prenom,
                       mf.date_naissance,
                       mf.sexe,
                       COALESCE(mf.groupe_sanguin, 'O+') AS groupe_sanguin,
                       COALESCE(u.telephone, '+225 00 00 00 00 00') AS telephone,
                       COALESCE(f.nom_famille, 'Patient individuel') AS nom_famille,
                       COALESCE(mf.allergies, 'Aucune') AS allergies,
                       COALESCE(mf.antecedents, 'RAS') AS antecedents,
                       (
                           SELECT MAX(c.date_creneau)
                           FROM rendez_vous r
                           JOIN creneaux c ON r.id_creneau = c.id_creneau
                           WHERE r.id_membre = mf.id_membre AND c.id_medecin = ?
                       ) AS derniere_visite
                FROM membres_famille mf
                LEFT JOIN familles f ON mf.id_famille = f.id_famille
                LEFT JOIN utilisateurs u ON COALESCE(mf.id_user, f.id_chef_famille) = u.id_user
                WHERE mf.id_medecin_referent = ?
                   OR f.id_medecin_referent = ?
                   OR EXISTS (
                       SELECT 1
                       FROM rendez_vous r
                       JOIN creneaux c ON r.id_creneau = c.id_creneau
                       WHERE r.id_membre = mf.id_membre AND c.id_medecin = ?
                   )
                ORDER BY derniere_visite DESC NULLS LAST, mf.id_membre DESC
                """;
        List<PatientMedecinItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            ps.setInt(2, idMedecin);
            ps.setInt(3, idMedecin);
            ps.setInt(4, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate dn = rs.getDate("date_naissance").toLocalDate();
                    int age = Math.max(0, LocalDate.now().getYear() - dn.getYear());
                    String ageSexe = age + " ans · " + rs.getString("sexe");
                    Date dv = rs.getDate("derniere_visite");
                    String dvStr = (dv != null) ? dv.toLocalDate().format(DATE_FR) : "—";

                    String allergies = rs.getString("allergies");
                    String antecedents = rs.getString("antecedents");
                    boolean aSurveiller = antecedents.contains("[À SURVEILLER]");
                    String notesPropres = "Allergies : " + allergies + " · Antécédents : "
                            + antecedents.replace("[À SURVEILLER]", "").trim();

                    list.add(new PatientMedecinItem(
                            rs.getInt("id_membre"),
                            rs.getString("prenom") + " " + rs.getString("nom"),
                            ageSexe,
                            rs.getString("groupe_sanguin"),
                            rs.getString("telephone"),
                            dvStr,
                            aSurveiller ? "À surveiller" : "Régulier",
                            notesPropres,
                            rs.getString("nom_famille"),
                            allergies,
                            antecedents
                    ));
                }
            }
        }
        return list;
    }

    public void basculerSuiviPatient(int idMembre, String antecedentsActuels, boolean aSurveiller) throws SQLException {
        String propre = antecedentsActuels == null ? "RAS" : antecedentsActuels.replace("[À SURVEILLER]", "").trim();
        if (propre.isEmpty()) propre = "RAS";
        String nouveau = aSurveiller ? "[À SURVEILLER] " + propre : propre;

        String sql = "UPDATE membres_famille SET antecedents = ? WHERE id_membre = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nouveau);
            ps.setInt(2, idMembre);
            ps.executeUpdate();
        }
    }

    public void ajouterPatientPourMedecin(int idMedecin, String nomComplet, String ageSexe,
                                          String groupe, String telephone, String notes) throws SQLException {
        String[] parts = (nomComplet == null ? "" : nomComplet.trim()).split("\\s+", 2);
        String prenom = parts.length > 0 && !parts[0].isEmpty() ? parts[0] : "Patient";
        String nom = parts.length > 1 ? parts[1] : prenom;

        String sexe = (ageSexe != null && ageSexe.toUpperCase().contains("F")) ? "F" : "M";
        int age = 25;
        if (ageSexe != null) {
            String digits = ageSexe.replaceAll("\\D+", "");
            if (!digits.isEmpty()) {
                try {
                    age = Math.min(110, Math.max(0, Integer.parseInt(digits)));
                } catch (NumberFormatException ignored) {}
            }
        }
        LocalDate dateNaissance = LocalDate.now().minusYears(age);
        String tel = (telephone == null || telephone.isBlank()) ? "+225 00 00 00 00 00" : telephone.trim();
        String obs = (notes == null || notes.isBlank()) ? "RAS" : notes.trim();
        String emailGen = (prenom + "." + nom + "." + System.currentTimeMillis() + "@keneya.ci")
                .toLowerCase().replaceAll("[^a-z0-9.@]", "");
        String baseMdp = nom.replaceAll("[^A-Za-z]", "").toUpperCase();
        if (baseMdp.isEmpty()) baseMdp = "PATIENT";
        String mdpGen = baseMdp + "_" + (1000 + new java.security.SecureRandom().nextInt(9000));

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idUser;
                try (PreparedStatement psU = conn.prepareStatement(
                        "INSERT INTO utilisateurs (nom, prenom, email, telephone, mot_de_passe, role, statut) VALUES (?, ?, ?, ?, ?, 'PATIENT', 'ACTIF') RETURNING id_user")) {
                    psU.setString(1, nom);
                    psU.setString(2, prenom);
                    psU.setString(3, emailGen);
                    psU.setString(4, tel);
                    psU.setString(5, mdpGen);
                    try (ResultSet rsU = psU.executeQuery()) {
                        rsU.next();
                        idUser = rsU.getInt(1);
                    }
                }

                String sqlMembre = """
                        INSERT INTO membres_famille (id_famille, id_user, id_medecin_referent, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents)
                        VALUES (NULL, ?, ?, ?, ?, ?, ?, ?, 'Patient individuel', 'Aucune', ?)
                        """;
                try (PreparedStatement psM = conn.prepareStatement(sqlMembre)) {
                    psM.setInt(1, idUser);
                    if (idMedecin > 0) psM.setInt(2, idMedecin);
                    else psM.setNull(2, Types.INTEGER);
                    psM.setString(3, nom);
                    psM.setString(4, prenom);
                    psM.setDate(5, Date.valueOf(dateNaissance));
                    psM.setString(6, sexe);
                    psM.setString(7, groupe);
                    psM.setString(8, obs);
                    psM.executeUpdate();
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

    // -------------------------------------------------------------------------
    // FACTURATION MEDECIN
    // -------------------------------------------------------------------------

    public List<FactureMedecinItem> listerFacturesMedecin(int idMedecin) throws SQLException {
        String sql = """
                SELECT f.id_facture,
                       f.numero_facture,
                       c.date_creneau,
                       (mf.prenom || ' ' || mf.nom) AS patient,
                       r.motif,
                       f.montant,
                       f.statut_paiement
                FROM factures f
                JOIN rendez_vous r ON f.id_rdv = r.id_rdv
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                JOIN membres_famille mf ON r.id_membre = mf.id_membre
                WHERE c.id_medecin = ?
                  AND f.statut_paiement <> 'ANNULEE'
                ORDER BY f.id_facture DESC
                """;
        List<FactureMedecinItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate d = rs.getDate("date_creneau").toLocalDate();
                    int montant = rs.getBigDecimal("montant").intValue();
                    String statutUi = "PAYEE".equalsIgnoreCase(rs.getString("statut_paiement")) ? "Payée" : "À payer";
                    list.add(new FactureMedecinItem(
                            rs.getInt("id_facture"),
                            rs.getString("numero_facture"),
                            d.format(DATE_FR),
                            rs.getString("patient"),
                            rs.getString("motif"),
                            montant,
                            statutUi
                    ));
                }
            }
        }
        return list;
    }

    public void emettreFacture(int idMedecin, int idMembre, String prestation, int montantTotal) throws SQLException {
        Integer idRdv = trouverRdvSansFacture(idMedecin, idMembre);
        if (idRdv == null) {
            idRdv = planifierRendezVous(idMedecin, idMembre, LocalDate.now(), LocalTime.now().withSecond(0).withNano(0), prestation);
        }
        cloturerRendezVous(idRdv, prestation, prestation, montantTotal);
    }

    public void encaisserFacture(int idFacture) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall("CALL sp_payer_facture(?, ?)")) {
            cs.setInt(1, idFacture);
            cs.setString(2, "Espèces");
            cs.execute();
        }
    }

    // -------------------------------------------------------------------------
    // HELPERS INTERNES
    // -------------------------------------------------------------------------

    private Integer trouverRdvConfirme(int idMedecin, int idMembre) throws SQLException {
        String sql = """
                SELECT r.id_rdv
                FROM rendez_vous r
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                WHERE c.id_medecin = ?
                  AND r.id_membre = ?
                  AND r.statut = 'CONFIRME'
                ORDER BY c.date_creneau ASC, c.heure_debut ASC
                LIMIT 1
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            ps.setInt(2, idMembre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private Integer trouverRdvSansFacture(int idMedecin, int idMembre) throws SQLException {
        String sql = """
                SELECT r.id_rdv
                FROM rendez_vous r
                JOIN creneaux c ON r.id_creneau = c.id_creneau
                LEFT JOIN factures f ON f.id_rdv = r.id_rdv
                WHERE c.id_medecin = ?
                  AND r.id_membre = ?
                  AND r.statut IN ('CONFIRME', 'TERMINE')
                  AND f.id_facture IS NULL
                ORDER BY c.date_creneau DESC, c.heure_debut DESC
                LIMIT 1
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedecin);
            ps.setInt(2, idMembre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static String versStatutRdvUi(String db) {
        if ("TERMINE".equalsIgnoreCase(db)) return "Terminé";
        if ("ANNULE".equalsIgnoreCase(db)) return "Annulé";
        return "Confirmé";
    }
}
