-- ============================================================================
-- PROJET KENEYA (V1.0) - TABLES COMPLEMENTAIRES BACK-END
-- Extension idempotente pour Référentiel, Cliniques, Paramètres, Sauvegardes et Documents
-- ============================================================================

CREATE TABLE IF NOT EXISTS specialites (
    id_specialite SERIAL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL UNIQUE,
    description TEXT NOT NULL DEFAULT '',
    statut VARCHAR(20) NOT NULL DEFAULT 'Actif' CHECK (statut IN ('Actif', 'Inactif'))
);

CREATE TABLE IF NOT EXISTS cliniques (
    id_clinique SERIAL PRIMARY KEY,
    nom VARCHAR(150) NOT NULL UNIQUE,
    ville VARCHAR(100) NOT NULL DEFAULT 'Abidjan',
    commune VARCHAR(100) NOT NULL DEFAULT 'Cocody',
    adresse VARCHAR(200) NOT NULL DEFAULT '',
    telephone VARCHAR(40) NOT NULL DEFAULT '',
    statut VARCHAR(20) NOT NULL DEFAULT 'Actif' CHECK (statut IN ('Actif', 'Inactif'))
);

CREATE TABLE IF NOT EXISTS parametres_plateforme (
    cle VARCHAR(100) PRIMARY KEY,
    valeur TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sauvegardes_historique (
    id_sauvegarde SERIAL PRIMARY KEY,
    date_sauvegarde VARCHAR(50) NOT NULL,
    type_sauvegarde VARCHAR(40) NOT NULL,
    duree VARCHAR(30) NOT NULL,
    taille VARCHAR(30) NOT NULL,
    etat VARCHAR(30) NOT NULL DEFAULT 'Validé'
);

CREATE TABLE IF NOT EXISTS documents_medicaux (
    id_document SERIAL PRIMARY KEY,
    id_famille INT NOT NULL REFERENCES familles(id_famille) ON DELETE CASCADE,
    id_membre INT NOT NULL REFERENCES membres_famille(id_membre) ON DELETE CASCADE,
    nom_document VARCHAR(200) NOT NULL,
    type_document VARCHAR(60) NOT NULL,
    date_ajout DATE NOT NULL DEFAULT CURRENT_DATE,
    auteur VARCHAR(150) NOT NULL,
    contenu_apercu TEXT NOT NULL DEFAULT '',
    chemin_local TEXT
);

-- Initialisation des spécialités de base (issues du référentiel médical)
INSERT INTO specialites (nom, description, statut) VALUES
    ('Médecine Générale', 'Soins primaires, suivi familial et orientation', 'Actif'),
    ('Pédiatrie', 'Suivi médical des nourrissons, enfants et adolescents', 'Actif'),
    ('Cardiologie', 'Prévention et traitement des maladies cardiovasculaires', 'Actif'),
    ('Gynécologie-Obstétrique', 'Santé féminine, suivi de grossesse et maternité', 'Actif'),
    ('Dermatologie', 'Pathologies cutanées, allergies et soins dermatologiques', 'Actif')
ON CONFLICT (nom) DO NOTHING;

-- Initialisation des cliniques partenaires
INSERT INTO cliniques (nom, ville, commune, adresse, telephone, statut) VALUES
    ('Polyclinique PISAM Cocody', 'Abidjan', 'Cocody', 'Boulevard Latrille', '+225 27 22 48 31 31', 'Actif'),
    ('Clinique Farah Marcory', 'Abidjan', 'Marcory', 'Boulevard Giscard d''Estaing', '+225 27 21 75 50 00', 'Actif'),
    ('Polyclinique Internationale Sainte Anne-Marie', 'Abidjan', 'Cocody', 'Avenue Joseph Blohorn', '+225 27 22 48 31 00', 'Actif'),
    ('Clinique La Rochelle Plateau', 'Abidjan', 'Plateau', 'Avenue Chardy', '+225 27 20 21 44 00', 'Actif'),
    ('Centre Médical Les Rosiers Angré', 'Abidjan', 'Cocody', 'Angré 8e Tranche', '+225 27 22 50 18 18', 'Actif')
ON CONFLICT (nom) DO NOTHING;

-- Paramètres généraux par défaut
INSERT INTO parametres_plateforme (cle, valeur) VALUES
    ('plateforme.nom', 'KENEYA — Gestion Médicale Familiale'),
    ('plateforme.support_email', 'support@keneya.ci'),
    ('plateforme.fuseau', 'Côte d''Ivoire (UTC+0)'),
    ('notif.validation_medecin', 'true'),
    ('notif.rapport_hebdo', 'true'),
    ('notif.echec_sauvegarde', 'true')
ON CONFLICT (cle) DO NOTHING;

-- Historique initial des sauvegardes si vide
INSERT INTO sauvegardes_historique (date_sauvegarde, type_sauvegarde, duree, taille, etat)
SELECT '15/12/2026 · 02h00', 'Complète', '4 min 12 s', '2,4 Go', 'Validé'
WHERE NOT EXISTS (SELECT 1 FROM sauvegardes_historique);
