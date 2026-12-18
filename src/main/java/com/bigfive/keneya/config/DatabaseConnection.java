package com.bigfive.keneya.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Fournit les connexions JDBC vers la base PostgreSQL keneya_db.
 * Lit les paramètres depuis /db.properties avec possibilité de surcharge via variables d'environnement.
 * Accepte aussi bien les URLs JDBC (jdbc:postgresql://...) que les URI cloud (postgresql://user:pass@host/db?sslmode=require).
 */
public final class DatabaseConnection {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/keneya_db";
    private static final String DEFAULT_USER = "postgres";

    private static final String url;
    private static final String user;
    private static final String password;
    private static volatile boolean extensionsVerifiees = false;

    static {
        Properties props = new Properties();
        try (InputStream in = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            System.err.println("Impossible de lire /db.properties : " + e.getMessage());
        }

        String rawUrl = lireConfig("KENEYA_DB_URL", props.getProperty("db.url"), DEFAULT_URL);
        String rawUser = lireConfig("KENEYA_DB_USER", props.getProperty("db.user"), DEFAULT_USER);
        String rawPassword = lireConfig("KENEYA_DB_PASSWORD", props.getProperty("db.password"), "");

        String resolvedUrl = rawUrl;
        String resolvedUser = rawUser;
        String resolvedPassword = rawPassword;

        if (rawUrl.startsWith("postgres://") || rawUrl.startsWith("postgresql://")) {
            try {
                URI uri = URI.create(rawUrl);
                String host = uri.getHost();
                int port = uri.getPort();
                String path = uri.getPath() == null ? "/keneya_db" : uri.getPath();
                String query = uri.getRawQuery();
                StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(host);
                if (port > 0) {
                    jdbc.append(":").append(port);
                }
                jdbc.append(path);
                if (query != null && !query.isBlank()) {
                    jdbc.append("?").append(query);
                }
                resolvedUrl = jdbc.toString();

                String userInfo = uri.getRawUserInfo();
                if (userInfo != null && !userInfo.isBlank()) {
                    String[] creds = userInfo.split(":", 2);
                    resolvedUser = URLDecoder.decode(creds[0], StandardCharsets.UTF_8);
                    if (creds.length > 1) {
                        resolvedPassword = URLDecoder.decode(creds[1], StandardCharsets.UTF_8);
                    }
                }
            } catch (IllegalArgumentException ignored) {
                // Conserve rawUrl si l'URI n'est pas parsable
            }
        }

        url = resolvedUrl;
        user = resolvedUser;
        password = resolvedPassword;
    }

    private DatabaseConnection() {
    }

    private static String lireConfig(String envKey, String propValue, String fallback) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        if (propValue != null && !propValue.isBlank()) {
            return propValue.trim();
        }
        return fallback;
    }

    public static String getUrl() {
        return url;
    }

    public static String getUser() {
        return user;
    }

    /**
     * Ouvre une nouvelle connexion JDBC vers PostgreSQL.
     */
    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(url, user, password);
        if (!extensionsVerifiees) {
            synchronized (DatabaseConnection.class) {
                if (!extensionsVerifiees) {
                    assurerTablesExtensions(conn);
                    extensionsVerifiees = true;
                }
            }
        }
        return conn;
    }

    /**
     * Crée uniquement les tables complémentaires (sans aucune insertion factice) si elles n'existent pas encore.
     */
    private static void assurerTablesExtensions(Connection conn) {
        String[] ddls = {
                """
                CREATE TABLE IF NOT EXISTS specialites (
                    id_specialite SERIAL PRIMARY KEY,
                    nom VARCHAR(100) NOT NULL UNIQUE,
                    description TEXT NOT NULL DEFAULT '',
                    statut VARCHAR(20) NOT NULL DEFAULT 'Actif' CHECK (statut IN ('Actif', 'Inactif'))
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS cliniques (
                    id_clinique SERIAL PRIMARY KEY,
                    nom VARCHAR(150) NOT NULL UNIQUE,
                    ville VARCHAR(100) NOT NULL DEFAULT 'Abidjan',
                    commune VARCHAR(100) NOT NULL DEFAULT 'Cocody',
                    adresse VARCHAR(200) NOT NULL DEFAULT '',
                    telephone VARCHAR(40) NOT NULL DEFAULT '',
                    statut VARCHAR(20) NOT NULL DEFAULT 'Actif' CHECK (statut IN ('Actif', 'Inactif'))
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS parametres_plateforme (
                    cle VARCHAR(100) PRIMARY KEY,
                    valeur TEXT NOT NULL
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS sauvegardes_historique (
                    id_sauvegarde SERIAL PRIMARY KEY,
                    date_sauvegarde VARCHAR(50) NOT NULL,
                    type_sauvegarde VARCHAR(40) NOT NULL,
                    duree VARCHAR(30) NOT NULL,
                    taille VARCHAR(30) NOT NULL,
                    etat VARCHAR(30) NOT NULL DEFAULT 'Validé'
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS documents_medicaux (
                    id_document SERIAL PRIMARY KEY,
                    id_famille INT REFERENCES familles(id_famille) ON DELETE CASCADE,
                    id_membre INT NOT NULL REFERENCES membres_famille(id_membre) ON DELETE CASCADE,
                    nom_document VARCHAR(200) NOT NULL,
                    type_document VARCHAR(60) NOT NULL,
                    date_ajout DATE NOT NULL DEFAULT CURRENT_DATE,
                    auteur VARCHAR(150) NOT NULL,
                    contenu_apercu TEXT NOT NULL DEFAULT '',
                    chemin_local TEXT
                )
                """
        };
        try (Statement st = conn.createStatement()) {
            for (String ddl : ddls) {
                try {
                    st.execute(ddl);
                } catch (SQLException ignored) {
                    // Ne bloque pas si certaines tables de base ne sont pas encore créées
                }
            }
        } catch (SQLException ignored) {
        }
    }

    /**
     * Vérifie rapidement que la base de données est joignable et authentifiable.
     */
    public static boolean testerConnexion() {
        return testerConnexionDetail() == null;
    }

    /**
     * Retourne null si la connexion PostgreSQL fonctionne, sinon le message d'erreur détaillé.
     */
    public static String testerConnexionDetail() {
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            if (conn != null && conn.isValid(3)) {
                return null;
            }
            return "Connexion PostgreSQL invalide (" + url + ").";
        } catch (SQLException e) {
            return "Connexion PostgreSQL impossible (" + url + ", utilisateur : " + user + ") : " + e.getMessage();
        }
    }
}
