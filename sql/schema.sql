-- ============================================================================
-- PROJET KƐNƐYA (V1.0) - GROUPE BIG FIVE
-- Script de création du schéma relationnel complet (PostgreSQL)
-- ============================================================================

-- Nettoyage préalable dans l'ordre inverse des dépendances (FK)
DROP TABLE IF EXISTS documents_medicaux CASCADE;
DROP TABLE IF EXISTS factures CASCADE;
DROP TABLE IF EXISTS vaccinations CASCADE;
DROP TABLE IF EXISTS rendez_vous CASCADE;
DROP TABLE IF EXISTS creneaux CASCADE;
DROP TABLE IF EXISTS membres_famille CASCADE;
DROP TABLE IF EXISTS familles CASCADE;
DROP TABLE IF EXISTS medecins CASCADE;
DROP TABLE IF EXISTS utilisateurs CASCADE;
DROP TABLE IF EXISTS sauvegardes_historique CASCADE;
DROP TABLE IF EXISTS parametres_plateforme CASCADE;
DROP TABLE IF EXISTS cliniques CASCADE;
DROP TABLE IF EXISTS specialites CASCADE;

-- 1. Table utilisateurs
CREATE TABLE utilisateurs (
    id_user SERIAL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    telephone VARCHAR(30) NOT NULL,
    mot_de_passe VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('PATIENT', 'MEDECIN', 'ADMIN')),
    statut VARCHAR(20) NOT NULL DEFAULT 'ACTIF' CHECK (statut IN ('ACTIF', 'SUSPENDU'))
);

-- 2. Table medecins
CREATE TABLE medecins (
    id_medecin SERIAL PRIMARY KEY,
    id_user INT NOT NULL UNIQUE REFERENCES utilisateurs(id_user) ON DELETE CASCADE,
    specialite VARCHAR(100) NOT NULL,
    numero_ordre VARCHAR(50) NOT NULL UNIQUE,
    clinique VARCHAR(150) NOT NULL,
    ville VARCHAR(100) NOT NULL,
    statut_validation VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE' CHECK (statut_validation IN ('EN_ATTENTE', 'VALIDE', 'REFUSE'))
);

-- 3. Table familles
CREATE TABLE familles (
    id_famille SERIAL PRIMARY KEY,
    nom_famille VARCHAR(100) NOT NULL,
    id_chef_famille INT NOT NULL UNIQUE REFERENCES utilisateurs(id_user) ON DELETE CASCADE,
    id_medecin_referent INT REFERENCES medecins(id_medecin) ON DELETE SET NULL
);

-- 4. Table membres_famille (membres des familles OU patients individuels si id_famille IS NULL)
CREATE TABLE membres_famille (
    id_membre SERIAL PRIMARY KEY,
    id_famille INT REFERENCES familles(id_famille) ON DELETE CASCADE,
    id_user INT UNIQUE REFERENCES utilisateurs(id_user) ON DELETE CASCADE,
    id_medecin_referent INT REFERENCES medecins(id_medecin) ON DELETE SET NULL,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    date_naissance DATE NOT NULL,
    sexe VARCHAR(10) NOT NULL CHECK (sexe IN ('M', 'F')),
    groupe_sanguin VARCHAR(5),
    lien_parente VARCHAR(50) NOT NULL,
    allergies TEXT,
    antecedents TEXT
);

-- 5. Table creneaux
CREATE TABLE creneaux (
    id_creneau SERIAL PRIMARY KEY,
    id_medecin INT NOT NULL REFERENCES medecins(id_medecin) ON DELETE CASCADE,
    date_creneau DATE NOT NULL,
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,
    clinique VARCHAR(150) NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'OUVERT' CHECK (statut IN ('OUVERT', 'RESERVE', 'ANNULE'))
);

-- 6. Table rendez_vous
CREATE TABLE rendez_vous (
    id_rdv SERIAL PRIMARY KEY,
    id_creneau INT NOT NULL REFERENCES creneaux(id_creneau) ON DELETE CASCADE,
    id_membre INT NOT NULL REFERENCES membres_famille(id_membre) ON DELETE CASCADE,
    motif TEXT NOT NULL,
    diagnostic TEXT,
    notes_medicales TEXT,
    statut VARCHAR(20) NOT NULL DEFAULT 'CONFIRME' CHECK (statut IN ('CONFIRME', 'TERMINE', 'ANNULE'))
);

-- RG-01 : Index unique partiel permettant de réserver à nouveau un créneau après annulation
CREATE UNIQUE INDEX uq_rdv_creneau_actif ON rendez_vous(id_creneau) WHERE statut = 'CONFIRME';

-- 7. Table vaccinations
CREATE TABLE vaccinations (
    id_vaccin SERIAL PRIMARY KEY,
    id_membre INT NOT NULL REFERENCES membres_famille(id_membre) ON DELETE CASCADE,
    nom_vaccin VARCHAR(150) NOT NULL,
    dose VARCHAR(50) NOT NULL,
    numero_lot VARCHAR(50) NOT NULL,
    date_administration DATE NOT NULL,
    date_prochain_rappel DATE,
    professionnel_sante VARCHAR(150) NOT NULL,
    statut VARCHAR(30) NOT NULL DEFAULT 'A_JOUR' CHECK (statut IN ('A_JOUR', 'RAPPEL_PROCHE', 'EN_RETARD'))
);

-- 8. Table factures
CREATE TABLE factures (
    id_facture SERIAL PRIMARY KEY,
    id_rdv INT NOT NULL UNIQUE REFERENCES rendez_vous(id_rdv) ON DELETE CASCADE,
    numero_facture VARCHAR(50) NOT NULL UNIQUE,
    montant DECIMAL(10, 2) NOT NULL CHECK (montant >= 0),
    statut_paiement VARCHAR(20) NOT NULL DEFAULT 'A_PAYER' CHECK (statut_paiement IN ('A_PAYER', 'PAYEE', 'ANNULEE')),
    mode_paiement VARCHAR(50),
    date_paiement TIMESTAMP
);

-- 9. Table specialites
CREATE TABLE specialites (
    id_specialite SERIAL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL UNIQUE,
    description TEXT NOT NULL DEFAULT '',
    statut VARCHAR(20) NOT NULL DEFAULT 'Actif' CHECK (statut IN ('Actif', 'Inactif'))
);

-- 10. Table cliniques
CREATE TABLE cliniques (
    id_clinique SERIAL PRIMARY KEY,
    nom VARCHAR(150) NOT NULL UNIQUE,
    ville VARCHAR(100) NOT NULL DEFAULT 'Abidjan',
    commune VARCHAR(100) NOT NULL DEFAULT 'Cocody',
    adresse VARCHAR(200) NOT NULL DEFAULT '',
    telephone VARCHAR(40) NOT NULL DEFAULT '',
    statut VARCHAR(20) NOT NULL DEFAULT 'Actif' CHECK (statut IN ('Actif', 'Inactif'))
);

-- 11. Table parametres_plateforme
CREATE TABLE parametres_plateforme (
    cle VARCHAR(100) PRIMARY KEY,
    valeur TEXT NOT NULL
);

-- 12. Table sauvegardes_historique
CREATE TABLE sauvegardes_historique (
    id_sauvegarde SERIAL PRIMARY KEY,
    date_sauvegarde VARCHAR(50) NOT NULL,
    type_sauvegarde VARCHAR(40) NOT NULL,
    duree VARCHAR(30) NOT NULL,
    taille VARCHAR(30) NOT NULL,
    etat VARCHAR(30) NOT NULL DEFAULT 'Validé'
);

-- 13. Table documents_medicaux
CREATE TABLE documents_medicaux (
    id_document SERIAL PRIMARY KEY,
    id_famille INT REFERENCES familles(id_famille) ON DELETE CASCADE,
    id_membre INT NOT NULL REFERENCES membres_famille(id_membre) ON DELETE CASCADE,
    nom_document VARCHAR(200) NOT NULL,
    type_document VARCHAR(60) NOT NULL,
    date_ajout DATE NOT NULL DEFAULT CURRENT_DATE,
    auteur VARCHAR(150) NOT NULL,
    contenu_apercu TEXT NOT NULL DEFAULT '',
    chemin_local TEXT
);
