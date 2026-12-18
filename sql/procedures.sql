-- =========================================================================
-- PROJET KENEYA 1.0 (EQUIPE BIG FIVE) - PROCEDURES STOCKEES (sql/procedures.sql)
-- Base de données : keneya_db (PostgreSQL)
-- =========================================================================

-- 1. Inscription d'un Patient (Famille si p_nom_famille renseigné, sinon Patient individuel)
CREATE OR REPLACE PROCEDURE sp_inscrire_patient(
    IN p_nom VARCHAR,
    IN p_prenom VARCHAR,
    IN p_email VARCHAR,
    IN p_telephone VARCHAR,
    IN p_mot_de_passe VARCHAR,
    IN p_nom_famille VARCHAR,
    IN p_date_naissance DATE,
    IN p_sexe VARCHAR,
    IN p_groupe_sanguin VARCHAR,
    INOUT p_id_user INT DEFAULT NULL,
    INOUT p_id_famille INT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO utilisateurs (nom, prenom, email, telephone, mot_de_passe, role, statut)
    VALUES (p_nom, p_prenom, p_email, p_telephone, p_mot_de_passe, 'PATIENT', 'ACTIF')
    RETURNING id_user INTO p_id_user;

    IF p_nom_famille IS NOT NULL AND TRIM(p_nom_famille) <> '' THEN
        INSERT INTO familles (nom_famille, id_chef_famille)
        VALUES (TRIM(p_nom_famille), p_id_user)
        RETURNING id_famille INTO p_id_famille;

        INSERT INTO membres_famille (id_famille, id_user, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents)
        VALUES (p_id_famille, p_id_user, p_nom, p_prenom, p_date_naissance, p_sexe, p_groupe_sanguin, 'Chef de famille', 'Aucune', 'RAS');
    ELSE
        p_id_famille := NULL;
        INSERT INTO membres_famille (id_famille, id_user, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents)
        VALUES (NULL, p_id_user, p_nom, p_prenom, p_date_naissance, p_sexe, p_groupe_sanguin, 'Patient individuel', 'Aucune', 'RAS');
    END IF;
END;
$$;

-- 2. Inscription d'un Médecin (Utilisateur + Fiche Médecin EN_ATTENTE)
CREATE OR REPLACE PROCEDURE sp_inscrire_medecin(
    IN p_nom VARCHAR,
    IN p_prenom VARCHAR,
    IN p_email VARCHAR,
    IN p_telephone VARCHAR,
    IN p_mot_de_passe VARCHAR,
    IN p_specialite VARCHAR,
    IN p_numero_ordre VARCHAR,
    IN p_clinique VARCHAR,
    IN p_ville VARCHAR,
    INOUT p_id_user INT DEFAULT NULL,
    INOUT p_id_medecin INT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO utilisateurs (nom, prenom, email, telephone, mot_de_passe, role, statut)
    VALUES (p_nom, p_prenom, p_email, p_telephone, p_mot_de_passe, 'MEDECIN', 'ACTIF')
    RETURNING id_user INTO p_id_user;

    INSERT INTO medecins (id_user, specialite, numero_ordre, clinique, ville, statut_validation)
    VALUES (p_id_user, p_specialite, p_numero_ordre, p_clinique, p_ville, 'EN_ATTENTE')
    RETURNING id_medecin INTO p_id_medecin;
END;
$$;

-- 3. Validation ou refus d'un Médecin par l'Admin
CREATE OR REPLACE PROCEDURE sp_valider_medecin(
    IN p_id_medecin INT,
    IN p_statut_validation VARCHAR -- 'VALIDE' ou 'REFUSE'
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE medecins
    SET statut_validation = p_statut_validation
    WHERE id_medecin = p_id_medecin;
END;
$$;

-- 4. Ajout d'un membre dans une famille existante
CREATE OR REPLACE PROCEDURE sp_ajouter_membre_famille(
    IN p_id_famille INT,
    IN p_nom VARCHAR,
    IN p_prenom VARCHAR,
    IN p_date_naissance DATE,
    IN p_sexe VARCHAR,
    IN p_groupe_sanguin VARCHAR,
    IN p_lien_parente VARCHAR,
    IN p_allergies TEXT,
    IN p_antecedents TEXT,
    INOUT p_id_membre INT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO membres_famille (id_famille, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents)
    VALUES (p_id_famille, p_nom, p_prenom, p_date_naissance, p_sexe, p_groupe_sanguin, p_lien_parente, p_allergies, p_antecedents)
    RETURNING id_membre INTO p_id_membre;
END;
$$;

-- 5. Création d'un créneau horaire par un médecin
CREATE OR REPLACE PROCEDURE sp_creer_creneau(
    IN p_id_medecin INT,
    IN p_date_creneau DATE,
    IN p_heure_debut TIME,
    IN p_heure_fin TIME,
    IN p_clinique VARCHAR,
    INOUT p_id_creneau INT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO creneaux (id_medecin, date_creneau, heure_debut, heure_fin, clinique, statut)
    VALUES (p_id_medecin, p_date_creneau, p_heure_debut, p_heure_fin, p_clinique, 'OUVERT')
    RETURNING id_creneau INTO p_id_creneau;
END;
$$;

-- 6. Réservation d'un rendez-vous (Crée le RDV + Verrouille le créneau en RESERVE)
CREATE OR REPLACE PROCEDURE sp_reserver_rendez_vous(
    IN p_id_creneau INT,
    IN p_id_membre INT,
    IN p_motif TEXT,
    INOUT p_id_rdv INT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_statut_creneau VARCHAR(20);
BEGIN
    SELECT statut INTO v_statut_creneau
    FROM creneaux
    WHERE id_creneau = p_id_creneau
    FOR UPDATE;

    IF v_statut_creneau IS NULL THEN
        RAISE EXCEPTION 'Créneau introuvable (id_creneau = %)', p_id_creneau;
    END IF;

    IF v_statut_creneau <> 'OUVERT' THEN
        RAISE EXCEPTION 'Ce créneau n''est plus disponible (statut actuel : %)', v_statut_creneau;
    END IF;

    INSERT INTO rendez_vous (id_creneau, id_membre, motif, statut)
    VALUES (p_id_creneau, p_id_membre, p_motif, 'CONFIRME')
    RETURNING id_rdv INTO p_id_rdv;

    UPDATE creneaux
    SET statut = 'RESERVE'
    WHERE id_creneau = p_id_creneau;
END;
$$;

-- 7. Clôture d'une consultation + Génération automatique de la facture (15 000 FCFA par défaut)
CREATE OR REPLACE PROCEDURE sp_terminer_consultation_et_facturer(
    IN p_id_rdv INT,
    IN p_diagnostic TEXT,
    IN p_notes_medicales TEXT,
    IN p_montant DECIMAL DEFAULT 15000.00,
    INOUT p_id_facture INT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_numero_facture VARCHAR(50);
BEGIN
    UPDATE rendez_vous
    SET diagnostic = p_diagnostic,
        notes_medicales = p_notes_medicales,
        statut = 'TERMINE'
    WHERE id_rdv = p_id_rdv;

    v_numero_facture := 'FAC-' || TO_CHAR(CURRENT_DATE, 'YYYY') || '-' || LPAD(p_id_rdv::TEXT, 4, '0');

    INSERT INTO factures (id_rdv, numero_facture, montant, statut_paiement)
    VALUES (p_id_rdv, v_numero_facture, COALESCE(p_montant, 15000.00), 'A_PAYER')
    ON CONFLICT (id_rdv) DO UPDATE
        SET montant = EXCLUDED.montant
    RETURNING id_facture INTO p_id_facture;
END;
$$;

-- 8. Règlement d'une facture
CREATE OR REPLACE PROCEDURE sp_payer_facture(
    IN p_id_facture INT,
    IN p_mode_paiement VARCHAR -- ex: 'Wave', 'Orange Money', 'Espèces', 'Carte'
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE factures
    SET statut_paiement = 'PAYEE',
        mode_paiement = p_mode_paiement,
        date_paiement = CURRENT_DATE
    WHERE id_facture = p_id_facture;
END;
$$;

-- 9. Annulation d'un rendez-vous (Libère le créneau + Annule la facture si existante)
CREATE OR REPLACE PROCEDURE sp_annuler_rendez_vous(
    IN p_id_rdv INT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_id_creneau INT;
BEGIN
    SELECT id_creneau INTO v_id_creneau
    FROM rendez_vous
    WHERE id_rdv = p_id_rdv;

    UPDATE rendez_vous
    SET statut = 'ANNULE'
    WHERE id_rdv = p_id_rdv;

    IF v_id_creneau IS NOT NULL THEN
        UPDATE creneaux
        SET statut = 'OUVERT'
        WHERE id_creneau = v_id_creneau;
    END IF;

    UPDATE factures
    SET statut_paiement = 'ANNULEE'
    WHERE id_rdv = p_id_rdv;
END;
$$;

-- 10. Enregistrement d'une vaccination dans le carnet numérique
CREATE OR REPLACE PROCEDURE sp_ajouter_vaccination(
    IN p_id_membre INT,
    IN p_nom_vaccin VARCHAR,
    IN p_dose VARCHAR,
    IN p_numero_lot VARCHAR,
    IN p_date_administration DATE,
    IN p_date_prochain_rappel DATE,
    IN p_professionnel_sante VARCHAR,
    IN p_statut VARCHAR,
    INOUT p_id_vaccin INT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO vaccinations (id_membre, nom_vaccin, dose, numero_lot, date_administration, date_prochain_rappel, professionnel_sante, statut)
    VALUES (p_id_membre, p_nom_vaccin, p_dose, p_numero_lot, p_date_administration, p_date_prochain_rappel, p_professionnel_sante, p_statut)
    RETURNING id_vaccin INTO p_id_vaccin;
END;
$$;
-- =========================================================================
-- PROCEDURES COMPLEMENTAIRES (MODIFICATIONS & SUPPRESSIONS SECONDAIRES)
-- =========================================================================

-- 11. Modification du profil médical ou civil d'un membre de famille
CREATE OR REPLACE PROCEDURE sp_modifier_membre_famille(
    IN p_id_membre INT,
    IN p_nom VARCHAR,
    IN p_prenom VARCHAR,
    IN p_date_naissance DATE,
    IN p_sexe VARCHAR,
    IN p_groupe_sanguin VARCHAR,
    IN p_lien_parente VARCHAR,
    IN p_allergies TEXT,
    IN p_antecedents TEXT
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE membres_famille
    SET nom = p_nom,
        prenom = p_prenom,
        date_naissance = p_date_naissance,
        sexe = p_sexe,
        groupe_sanguin = p_groupe_sanguin,
        lien_parente = p_lien_parente,
        allergies = p_allergies,
        antecedents = p_antecedents
    WHERE id_membre = p_id_membre;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Membre de famille introuvable (id_membre = %)', p_id_membre;
    END IF;
END;
$$;

-- 12. Choix ou changement du médecin référent d'une famille (uniquement un médecin VALIDE)
CREATE OR REPLACE PROCEDURE sp_affecter_medecin_referent(
    IN p_id_famille INT,
    IN p_id_medecin INT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_statut_medecin VARCHAR(20);
BEGIN
    SELECT statut_validation INTO v_statut_medecin
    FROM medecins
    WHERE id_medecin = p_id_medecin;

    IF v_statut_medecin IS NULL THEN
        RAISE EXCEPTION 'Médecin introuvable (id_medecin = %)', p_id_medecin;
    END IF;

    IF v_statut_medecin <> 'VALIDE' THEN
        RAISE EXCEPTION 'Impossible d''affecter ce médecin : son compte n''est pas encore validé (statut : %)', v_statut_medecin;
    END IF;

    UPDATE familles
    SET id_medecin_referent = p_id_medecin
    WHERE id_famille = p_id_famille;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Famille introuvable (id_famille = %)', p_id_famille;
    END IF;
END;
$$;

-- 12b. Choix ou changement du médecin référent d'un patient individuel (uniquement un médecin VALIDE)
CREATE OR REPLACE PROCEDURE sp_affecter_medecin_referent_patient(
    IN p_id_membre INT,
    IN p_id_medecin INT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_statut_medecin VARCHAR(20);
BEGIN
    SELECT statut_validation INTO v_statut_medecin
    FROM medecins
    WHERE id_medecin = p_id_medecin;

    IF v_statut_medecin IS NULL THEN
        RAISE EXCEPTION 'Médecin introuvable (id_medecin = %)', p_id_medecin;
    END IF;

    IF v_statut_medecin <> 'VALIDE' THEN
        RAISE EXCEPTION 'Impossible d''affecter ce médecin : son compte n''est pas encore validé (statut : %)', v_statut_medecin;
    END IF;

    UPDATE membres_famille
    SET id_medecin_referent = p_id_medecin
    WHERE id_membre = p_id_membre;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Patient introuvable (id_membre = %)', p_id_membre;
    END IF;
END;
$$;

-- 13. Activation ou suspension d'un compte utilisateur par l'Admin
CREATE OR REPLACE PROCEDURE sp_changer_statut_utilisateur(
    IN p_id_user INT,
    IN p_statut VARCHAR -- ex: 'ACTIF' ou 'SUSPENDU'
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE utilisateurs
    SET statut = p_statut
    WHERE id_user = p_id_user;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Utilisateur introuvable (id_user = %)', p_id_user;
    END IF;
END;
$$;

-- 14. Suppression d'un créneau par un médecin (uniquement s'il est encore OUVERT)
CREATE OR REPLACE PROCEDURE sp_supprimer_creneau(
    IN p_id_creneau INT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_statut_creneau VARCHAR(20);
BEGIN
    SELECT statut INTO v_statut_creneau
    FROM creneaux
    WHERE id_creneau = p_id_creneau
    FOR UPDATE;

    IF v_statut_creneau IS NULL THEN
        RAISE EXCEPTION 'Créneau introuvable (id_creneau = %)', p_id_creneau;
    END IF;

    IF v_statut_creneau <> 'OUVERT' THEN
        RAISE EXCEPTION 'Suppression refusée : ce créneau est déjà réservé ou clôturé (statut : %)', v_statut_creneau;
    END IF;

    DELETE FROM creneaux
    WHERE id_creneau = p_id_creneau;
END;
$$;

