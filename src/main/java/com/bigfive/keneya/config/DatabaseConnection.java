package com.bigfive.keneya.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fournit les connexions JDBC vers la base PostgreSQL keneya_db.
 * Lit les paramètres depuis /db.properties avec possibilité de surcharge via variables d'environnement.
 */
public final class DatabaseConnection {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/keneya_db";
    private static final String DEFAULT_USER = "postgres";

    private static final String url;
    private static final String user;
    private static final String password;

    static {
        Properties props = new Properties();
        try (InputStream in = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            System.err.println("Impossible de lire /db.properties : " + e.getMessage());
        }

        url = lireConfig("KENEYA_DB_URL", props.getProperty("db.url"), DEFAULT_URL);
        user = lireConfig("KENEYA_DB_USER", props.getProperty("db.user"), DEFAULT_USER);
        password = lireConfig("KENEYA_DB_PASSWORD", props.getProperty("db.password"), "");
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

    /**
     * Ouvre une nouvelle connexion JDBC vers PostgreSQL.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Vérifie rapidement que la base de données est joignable et authentifiable.
     */
    public static boolean testerConnexion() {
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(3);
        } catch (SQLException e) {
            System.err.println("Erreur de connexion PostgreSQL (" + url + ") : " + e.getMessage());
            return false;
        }
    }
}
