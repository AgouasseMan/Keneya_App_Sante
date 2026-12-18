package com.bigfive.keneya.dao;

import com.bigfive.keneya.config.DatabaseConnection;
import com.bigfive.keneya.util.SessionManager;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Accès aux données d'authentification et de profil utilisateur PostgreSQL.
 */
public class AuthDAO {

    public static final Set<String> ADMINS_AUTORISES = Set.of(
            "adon.loic@keneya.ci",
            "adou.kobenan@keneya.ci",
            "agamah.kossi@keneya.ci",
            "akre.agouasse@keneya.ci",
            "alladaye.christian@keneya.ci"
    );

    public record AuthResult(boolean succes, String messageErreur) {
        public static AuthResult ok() {
            return new AuthResult(true, null);
        }

        public static AuthResult erreur(String message) {
            return new AuthResult(false, message);
        }
    }

    private static final String SQL_LOGIN = """
            SELECT u.id_user,
                   u.nom,
                   u.prenom,
                   u.email,
                   u.mot_de_passe,
                   u.role,
                   u.statut,
                   f.id_famille,
                   f.nom_famille,
                   mf_self.id_membre AS id_membre_self,
                   m.id_medecin,
                   m.specialite,
                   m.clinique,
                   m.statut_validation
            FROM utilisateurs u
            LEFT JOIN familles f ON f.id_chef_famille = u.id_user
            LEFT JOIN membres_famille mf_self ON mf_self.id_user = u.id_user
            LEFT JOIN medecins m ON m.id_user = u.id_user
            WHERE LOWER(u.email) = LOWER(?)
              AND u.role = ?
            LIMIT 1
            """;

    /**
     * Vérifie les identifiants en base et initialise {@link SessionManager} en cas de succès.
     */
    public AuthResult authentifier(String email, String motDePasse, String roleAttendu) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
            return AuthResult.erreur("Veuillez renseigner votre e-mail et votre mot de passe.");
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_LOGIN)) {

            ps.setString(1, email.trim());
            ps.setString(2, roleAttendu);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return AuthResult.erreur("Identifiants incorrects pour l'espace " + libelleRole(roleAttendu) + ".");
                }

                String mdpStocke = rs.getString("mot_de_passe");
                if (!motDePasse.equals(mdpStocke)) {
                    return AuthResult.erreur("Mot de passe incorrect.");
                }

                String statut = rs.getString("statut");
                if (!"ACTIF".equalsIgnoreCase(statut)) {
                    return AuthResult.erreur("Ce compte est actuellement suspendu. Contactez l'administrateur.");
                }

                if ("ADMIN".equals(roleAttendu)) {
                    String emailDb = rs.getString("email");
                    if (emailDb == null || !ADMINS_AUTORISES.contains(emailDb.trim().toLowerCase())) {
                        return AuthResult.erreur("Accès administrateur réservé aux 5 administrateurs autorisés.");
                    }
                }

                if ("MEDECIN".equals(roleAttendu)) {
                    String statutValidation = rs.getString("statut_validation");
                    if (!"VALIDE".equalsIgnoreCase(statutValidation)) {
                        String etat = "EN_ATTENTE".equalsIgnoreCase(statutValidation)
                                ? "en attente de validation"
                                : "refusé";
                        return AuthResult.erreur("Accès médecin indisponible : votre dossier est " + etat + ".");
                    }
                }

                int idUser = rs.getInt("id_user");
                int idFamille = rs.getInt("id_famille");
                int idMembreSelf = rs.getInt("id_membre_self");
                int idMedecin = rs.getInt("id_medecin");
                String prenom = rs.getString("prenom");
                String nom = rs.getString("nom");
                String nomComplet = ("MEDECIN".equals(roleAttendu) ? "Dr. " : "") + prenom + " " + nom;

                String sousTitre = construireSousTitre(
                        roleAttendu,
                        rs.getString("nom_famille"),
                        idMembreSelf,
                        rs.getString("specialite"),
                        rs.getString("clinique")
                );

                SessionManager.ouvrirSession(
                        idUser,
                        idFamille,
                        idMembreSelf,
                        idMedecin,
                        nomComplet.trim(),
                        rs.getString("email"),
                        roleAttendu,
                        sousTitre
                );
                return AuthResult.ok();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return AuthResult.erreur("Connexion à la base PostgreSQL impossible (" + e.getMessage() + ").");
        }
    }

    public AuthResult inscrirePatient(String nom, String prenom, String email, String telephone,
                                      String motDePasse, String nomFamille, LocalDate dateNaissance,
                                      String sexe, String groupeSanguin) {
        String sql = "CALL sp_inscrire_patient(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall(sql)) {
            cs.setString(1, nom.trim());
            cs.setString(2, prenom.trim());
            cs.setString(3, email.trim().toLowerCase());
            cs.setString(4, telephone.trim());
            cs.setString(5, motDePasse);
            cs.setString(6, nomFamille == null ? "" : nomFamille.trim());
            cs.setDate(7, Date.valueOf(dateNaissance));
            cs.setString(8, sexe);
            cs.setString(9, groupeSanguin);
            cs.registerOutParameter(10, Types.INTEGER);
            cs.setNull(10, Types.INTEGER);
            cs.registerOutParameter(11, Types.INTEGER);
            cs.setNull(11, Types.INTEGER);
            cs.execute();
            return AuthResult.ok();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                return AuthResult.erreur("Cette adresse e-mail est déjà utilisée.");
            }
            return AuthResult.erreur("Erreur inscription patient : " + e.getMessage());
        }
    }

    public AuthResult inscrireMedecin(String nom, String prenom, String email, String telephone,
                                      String motDePasse, String specialite, String numeroOrdre,
                                      String clinique, String ville) {
        String sql = "CALL sp_inscrire_medecin(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             CallableStatement cs = conn.prepareCall(sql)) {
            cs.setString(1, nom.trim());
            cs.setString(2, prenom.trim());
            cs.setString(3, email.trim().toLowerCase());
            cs.setString(4, telephone.trim());
            cs.setString(5, motDePasse);
            cs.setString(6, specialite.trim());
            cs.setString(7, numeroOrdre.trim());
            cs.setString(8, clinique.trim());
            cs.setString(9, ville.trim());
            cs.registerOutParameter(10, Types.INTEGER);
            cs.setNull(10, Types.INTEGER);
            cs.registerOutParameter(11, Types.INTEGER);
            cs.setNull(11, Types.INTEGER);
            cs.execute();
            return AuthResult.ok();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                return AuthResult.erreur("E-mail ou numéro d'ordre déjà enregistré.");
            }
            return AuthResult.erreur("Erreur inscription médecin : " + e.getMessage());
        }
    }

    public List<String> listerNomsActifs(String table) {
        if (!"specialites".equals(table) && !"cliniques".equals(table)) {
            return List.of();
        }
        String sql = "SELECT nom FROM " + table + " WHERE statut = 'Actif' ORDER BY nom";
        List<String> res = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                res.add(rs.getString(1));
            }
        } catch (SQLException ignored) {}

        if (res.isEmpty()) {
            String colMed = "specialites".equals(table) ? "specialite" : "clinique";
            String sqlMed = "SELECT DISTINCT " + colMed + " FROM medecins WHERE " + colMed + " IS NOT NULL AND TRIM(" + colMed + ") <> '' ORDER BY 1";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlMed);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(rs.getString(1));
                }
            } catch (SQLException ignored) {}
        }
        return res;
    }

    public boolean verifierEmailExiste(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return false;
        }
        String sql = "SELECT 1 FROM utilisateurs WHERE LOWER(email) = LOWER(?) LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static String construireSousTitre(String role, String nomFamille, int idMembreSelf,
                                                String specialite, String clinique) {
        if ("ADMIN".equals(role)) {
            return "Administrateur · KENEYA";
        }
        if ("MEDECIN".equals(role)) {
            if (specialite != null && clinique != null) {
                return specialite + " · " + clinique;
            }
            return "Médecin · KENEYA";
        }
        if (nomFamille != null && !nomFamille.isBlank()) {
            return "Patient · " + nomFamille;
        }
        if (idMembreSelf > 0) {
            return "Patient individuel · KENEYA";
        }
        return "Patient · KENEYA";
    }

    private static String libelleRole(String role) {
        return switch (role) {
            case "MEDECIN" -> "Médecin";
            case "ADMIN" -> "Administrateur";
            default -> "Patient";
        };
    }
}
