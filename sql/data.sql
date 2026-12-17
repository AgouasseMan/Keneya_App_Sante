-- ============================================================================
-- PROJET KƐNƐYA (V1.0) - GROUPE BIG FIVE
-- Jeu de données de démonstration (Famille Koné, Dr. Yao Kouassi, Dr. Brou Koffi, PISAM)
-- Auteur : Agamah
-- ============================================================================

-- 1. Insertion des utilisateurs (1 Admin, 2 Médecins, 1 Chef de famille)
INSERT INTO utilisateurs (nom, prenom, email, telephone, mot_de_passe, role, statut) VALUES
('Admin', 'Système', 'admin@keneya.ci', '+225 0102030405', '1234', 'ADMIN', 'ACTIF'),
('Yao', 'Kouassi', 'dr.yao@pisam.ci', '+225 0708091011', '1234', 'MEDECIN', 'ACTIF'),
('Brou', 'Koffi', 'dr.brou@pisam.ci', '+225 0506070809', '1234', 'MEDECIN', 'ACTIF'),
('Koné', 'Moussa', 'moussa.kone@gmail.com', '+225 0748592613', '1234', 'PATIENT', 'ACTIF');

-- 2. Insertion des médecins (Dr. Yao Kouassi validé, Dr. Brou Koffi en attente pour démo Admin)
INSERT INTO medecins (id_user, specialite, numero_ordre, clinique, ville, statut_validation) VALUES
(2, 'Médecine Générale', 'ONMCI-2018-4521', 'Polyclinique PISAM Cocody', 'Abidjan', 'VALIDE'),
(3, 'Pédiatrie', 'ONMCI-2021-7890', 'Polyclinique PISAM Cocody', 'Abidjan', 'EN_ATTENTE');

-- 3. Insertion de la Famille Koné (rattachée au Dr. Yao Kouassi comme médecin référent)
INSERT INTO familles (nom_famille, id_chef_famille, id_medecin_referent) VALUES
('Famille Koné', 4, 1);

-- 4. Insertion des membres de la Famille Koné
INSERT INTO membres_famille (id_famille, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents) VALUES
(1, 'Koné', 'Moussa', '1985-04-12', 'M', 'O+', 'Chef de famille', 'Aucune', 'Hypertension légère suivie'),
(1, 'Koné', 'Aminata', '1989-09-23', 'F', 'A+', 'Conjointe', 'Pénicilline', 'Asthme léger'),
(1, 'Koné', 'Aya', '2021-06-15', 'F', 'O+', 'Enfant', 'Arachides', 'Néant'),
(1, 'Koné', 'Junior', '2024-11-02', 'M', 'A+', 'Enfant', 'Aucune', 'Néant');

-- 5. Insertion des créneaux du Dr. Yao Kouassi à la Polyclinique PISAM Cocody
INSERT INTO creneaux (id_medecin, date_creneau, heure_debut, heure_fin, clinique, statut) VALUES
(1, '2026-12-15', '09:00:00', '09:30:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
(1, '2026-12-17', '10:30:00', '11:00:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
(1, '2026-12-18', '14:00:00', '14:30:00', 'Polyclinique PISAM Cocody', 'OUVERT'),
(1, '2026-12-18', '15:00:00', '15:30:00', 'Polyclinique PISAM Cocody', 'OUVERT');

-- 6. Insertion des rendez-vous (1 consultation terminée + 1 rendez-vous confirmé à venir)
INSERT INTO rendez_vous (id_creneau, id_membre, motif, diagnostic, notes_medicales, statut) VALUES
(1, 3, 'Fièvre persistante et contrôle pédiatrique', 'Angine virale bénigne', 'Prescription paracétamol et hydratation régulière pendant 5 jours.', 'TERMINE'),
(2, 1, 'Bilan de santé annuel et contrôle tension', NULL, NULL, 'CONFIRME');

-- 7. Insertion des vaccinations individuelles par membre
INSERT INTO vaccinations (id_membre, nom_vaccin, dose, numero_lot, date_administration, date_prochain_rappel, professionnel_sante, statut) VALUES
(1, 'Fièvre Jaune (Stamaril)', 'Dose unique', 'LOT-FJ-2020-88', '2020-03-10', NULL, 'Dr. Yao Kouassi', 'A_JOUR'),
(3, 'ROR (Rougeole-Oreillons-Rubéole)', 'Dose 1', 'LOT-ROR-2022-14', '2022-07-20', '2027-07-20', 'Dr. Yao Kouassi', 'A_JOUR'),
(4, 'DTCoq-Polio-Hib', 'Dose 2', 'LOT-DTP-2025-09', '2025-02-15', '2026-12-20', 'Dr. Yao Kouassi', 'RAPPEL_PROCHE');

-- 8. Insertion des factures en FCFA (15 000 FCFA)
INSERT INTO factures (id_rdv, numero_facture, montant, statut_paiement, mode_paiement, date_paiement) VALUES
(1, 'FAC-2026-0001', 15000.00, 'A_PAYER', NULL, NULL);

-- =========================================================================
-- AJOUT DE 5 ADMINISTRATEURS, 15 PATIENTS ET 5 MEDECINS (LISTE L2 CS 26-27)
-- Mot de passe commun : Passer123!
-- =========================================================================

-- 1. LES 5 PREMIERS NOMS DE LA LISTE EN TANT QU'ADMINISTRATEURS
INSERT INTO utilisateurs (nom, prenom, email, telephone, mot_de_passe, role, statut)
VALUES
    ('ADON', 'Loïc Otniel', 'adon.loic@keneya.ci', '+225 07 10 20 30 01', 'Passer123!', 'ADMIN', 'ACTIF'),
    ('ADOU', 'Kobenan Habbib Emmanuel', 'adou.kobenan@keneya.ci', '+225 07 10 20 30 02', 'Passer123!', 'ADMIN', 'ACTIF'),
    ('AGAMAH', 'Kossi Mamadi Karl-Elvis', 'agamah.kossi@keneya.ci', '+225 07 10 20 30 03', 'Passer123!', 'ADMIN', 'ACTIF'),
    ('AKRE', 'Agouasse Steve Mac Aurel', 'akre.agouasse@keneya.ci', '+225 07 10 20 30 04', 'Passer123!', 'ADMIN', 'ACTIF'),
    ('ALLADAYE', 'Christian Tolidji Uriel', 'alladaye.christian@keneya.ci', '+225 07 10 20 30 05', 'Passer123!', 'ADMIN', 'ACTIF')
ON CONFLICT (email) DO NOTHING;

-- 2. 15 PATIENTS TIRÉS AU HASARD (UTILISATEUR + FAMILLE + MEMBRE CHEF DE FAMILLE)
CALL sp_inscrire_patient('DIABAGATE', 'Ilias Hassane', 'diabagate.ilias@gmail.com', '+225 05 40 50 60 01', 'Passer123!', 'Famille DIABAGATE', '2005-03-14', 'M', 'O+', NULL, NULL);
CALL sp_inscrire_patient('KOUADIO', 'Ketsia Marie-Aude Affoua', 'kouadio.ketsia@gmail.com', '+225 05 40 50 60 02', 'Passer123!', 'Famille KOUADIO', '2006-07-22', 'F', 'A+', NULL, NULL);
CALL sp_inscrire_patient('OULAYE', 'Daple Evariste', 'oulaye.daple@gmail.com', '+225 05 40 50 60 03', 'Passer123!', 'Famille OULAYE', '2004-11-05', 'M', 'B+', NULL, NULL);
CALL sp_inscrire_patient('KOUAKOU', 'Grace Eliane', 'kouakou.grace@gmail.com', '+225 05 40 50 60 04', 'Passer123!', 'Famille KOUAKOU', '2006-01-19', 'F', 'O+', NULL, NULL);
CALL sp_inscrire_patient('TIESSE LOU', 'Nanzie Alliance Sephora Precieuse', 'tiesselou.nanzie@gmail.com', '+225 05 40 50 60 05', 'Passer123!', 'Famille TIESSE LOU', '2005-09-30', 'F', 'AB+', NULL, NULL);
CALL sp_inscrire_patient('DE BLAISE', 'N''da Ametchi Pierre-Jonathan', 'deblaise.nda@gmail.com', '+225 05 40 50 60 06', 'Passer123!', 'Famille DE BLAISE', '2004-06-12', 'M', 'A-', NULL, NULL);
CALL sp_inscrire_patient('KADJO', 'Kadjo Joel Timothee', 'kadjo.kadjo@gmail.com', '+225 05 40 50 60 07', 'Passer123!', 'Famille KADJO', '2005-12-03', 'M', 'O+', NULL, NULL);
CALL sp_inscrire_patient('SILUE', 'Gnenema Aboubacar Kader', 'silue.gnenema@gmail.com', '+225 05 40 50 60 08', 'Passer123!', 'Famille SILUE', '2004-08-25', 'M', 'B+', NULL, NULL);
CALL sp_inscrire_patient('TAH', 'Guelasse Ariel Yohann Mondesir', 'tah.guelasse@gmail.com', '+225 05 40 50 60 09', 'Passer123!', 'Famille TAH', '2005-02-17', 'M', 'A+', NULL, NULL);
CALL sp_inscrire_patient('SERI', 'Zadje Ange Michael Emerson', 'seri.zadje@gmail.com', '+225 05 40 50 60 10', 'Passer123!', 'Famille SERI', '2005-10-08', 'M', 'O-', NULL, NULL);
CALL sp_inscrire_patient('N''DOLI', 'Moaye Marie Eunice Naomi', 'ndoli.moaye@gmail.com', '+225 05 40 50 60 11', 'Passer123!', 'Famille N''DOLI', '2006-04-29', 'F', 'B-', NULL, NULL);
CALL sp_inscrire_patient('SEYNOU', 'Fatim', 'seynou.fatim@gmail.com', '+225 05 40 50 60 12', 'Passer123!', 'Famille SEYNOU', '2006-08-11', 'F', 'O+', NULL, NULL);
CALL sp_inscrire_patient('TAYE', 'Christ Emmanuel', 'taye.christ@gmail.com', '+225 05 40 50 60 13', 'Passer123!', 'Famille TAYE', '2005-05-21', 'M', 'A+', NULL, NULL);
CALL sp_inscrire_patient('OUATTARA', 'Pebargnana Nourdine', 'ouattara.pebargnana@gmail.com', '+225 05 40 50 60 14', 'Passer123!', 'Famille OUATTARA', '2004-09-16', 'M', 'B+', NULL, NULL);
CALL sp_inscrire_patient('N''GORAN', 'Lael Jean Charles', 'ngoran.lael@gmail.com', '+225 05 40 50 60 15', 'Passer123!', 'Famille N''GORAN', '2005-07-04', 'M', 'O+', NULL, NULL);

-- 3. 5 MEDECINS TIRÉS PARMI LE RESTE DE LA LISTE (UTILISATEUR + FICHE MEDECIN)
CALL sp_inscrire_medecin('DJOCROU', 'Romeo Chris Emmanuel', 'dr.djocrou.romeo@keneya.ci', '+225 01 70 80 90 01', 'Passer123!', 'Cardiologie', 'ONMCI-2026-101', 'Polyclinique PISAM Cocody', 'Abidjan', NULL, NULL);
CALL sp_inscrire_medecin('YAPO', 'Soukoule Cheick Oumar Jordan', 'dr.yapo.soukoule@keneya.ci', '+225 01 70 80 90 02', 'Passer123!', 'Gynécologie-Obstétrique', 'ONMCI-2026-102', 'Clinique Farah Marcory', 'Abidjan', NULL, NULL);
CALL sp_inscrire_medecin('COULIBALY', 'Tenena Louis Melvine', 'dr.coulibaly.tenena@keneya.ci', '+225 01 70 80 90 03', 'Passer123!', 'Dermatologie', 'ONMCI-2026-103', 'Polyclinique Internationale Sainte Anne-Marie', 'Abidjan', NULL, NULL);
CALL sp_inscrire_medecin('ANVO', 'Amon Emeraude Murielle', 'dr.anvo.amon@keneya.ci', '+225 01 70 80 90 04', 'Passer123!', 'Pédiatrie', 'ONMCI-2026-104', 'Clinique La Rochelle Plateau', 'Abidjan', NULL, NULL);
CALL sp_inscrire_medecin('N''CHO', 'N''chacou Chris-Roland Patrice', 'dr.ncho.nchacou@keneya.ci', '+225 01 70 80 90 05', 'Passer123!', 'Médecine Générale', 'ONMCI-2026-105', 'Centre Médical Les Rosiers Angré', 'Abidjan', NULL, NULL);

-- Validation des 4 premiers médecins (le 5e reste EN_ATTENTE pour tester l'espace Admin)
UPDATE medecins
SET statut_validation = 'VALIDE'
WHERE numero_ordre IN ('ONMCI-2026-101', 'ONMCI-2026-102', 'ONMCI-2026-103', 'ONMCI-2026-104');

-- 4. AJOUT DE 10 CRENEAUX HORAIRES ET DE 4 RENDEZ-VOUS (BLOC PL/pgSQL)
DO $$
DECLARE
    v_med_djocrou   INT;
    v_med_yapo      INT;
    v_med_coulibaly INT;
    v_med_anvo      INT;
    v_creneau_id    INT;
    v_membre_id     INT;
    v_rdv_id        INT;
BEGIN
    SELECT m.id_medecin INTO v_med_djocrou
    FROM medecins m JOIN utilisateurs u ON m.id_user = u.id_user
    WHERE u.email = 'dr.djocrou.romeo@keneya.ci';

    SELECT m.id_medecin INTO v_med_yapo
    FROM medecins m JOIN utilisateurs u ON m.id_user = u.id_user
    WHERE u.email = 'dr.yapo.soukoule@keneya.ci';

    SELECT m.id_medecin INTO v_med_coulibaly
    FROM medecins m JOIN utilisateurs u ON m.id_user = u.id_user
    WHERE u.email = 'dr.coulibaly.tenena@keneya.ci';

    SELECT m.id_medecin INTO v_med_anvo
    FROM medecins m JOIN utilisateurs u ON m.id_user = u.id_user
    WHERE u.email = 'dr.anvo.amon@keneya.ci';

    -- Création des 10 créneaux (statut 'OUVERT')
    CALL sp_creer_creneau(v_med_djocrou,   '2026-12-17', '08:30', '09:00', 'Polyclinique PISAM Cocody', v_creneau_id);
    CALL sp_creer_creneau(v_med_djocrou,   '2026-12-17', '09:30', '10:00', 'Polyclinique PISAM Cocody', v_creneau_id);
    CALL sp_creer_creneau(v_med_djocrou,   '2026-12-18', '14:00', '14:30', 'Polyclinique PISAM Cocody', v_creneau_id);

    CALL sp_creer_creneau(v_med_yapo,      '2026-12-17', '10:00', '10:30', 'Clinique Farah Marcory', v_creneau_id);
    CALL sp_creer_creneau(v_med_yapo,      '2026-12-18', '11:00', '11:30', 'Clinique Farah Marcory', v_creneau_id);
    CALL sp_creer_creneau(v_med_yapo,      '2026-12-21', '09:00', '09:30', 'Clinique Farah Marcory', v_creneau_id);

    CALL sp_creer_creneau(v_med_coulibaly, '2026-12-18', '08:30', '09:00', 'Polyclinique Internationale Sainte Anne-Marie', v_creneau_id);
    CALL sp_creer_creneau(v_med_coulibaly, '2026-12-19', '10:30', '11:00', 'Polyclinique Internationale Sainte Anne-Marie', v_creneau_id);

    CALL sp_creer_creneau(v_med_anvo,      '2026-12-18', '15:00', '15:30', 'Clinique La Rochelle Plateau', v_creneau_id);
    CALL sp_creer_creneau(v_med_anvo,      '2026-12-21', '10:00', '10:30', 'Clinique La Rochelle Plateau', v_creneau_id);

    -- Réservation de 4 rendez-vous (verrouille 4 créneaux en 'RESERVE', laisse 6 'OUVERT')
    SELECT id_creneau INTO v_creneau_id FROM creneaux
    WHERE id_medecin = v_med_djocrou AND date_creneau = '2026-12-17' AND heure_debut = '08:30' LIMIT 1;
    SELECT mf.id_membre INTO v_membre_id
    FROM membres_famille mf JOIN familles f ON mf.id_famille = f.id_famille JOIN utilisateurs u ON f.id_chef_famille = u.id_user
    WHERE u.email = 'diabagate.ilias@gmail.com' LIMIT 1;
    CALL sp_reserver_rendez_vous(v_creneau_id, v_membre_id, 'Bilan cardiovasculaire annuel', v_rdv_id);

    SELECT id_creneau INTO v_creneau_id FROM creneaux
    WHERE id_medecin = v_med_yapo AND date_creneau = '2026-12-17' AND heure_debut = '10:00' LIMIT 1;
    SELECT mf.id_membre INTO v_membre_id
    FROM membres_famille mf JOIN familles f ON mf.id_famille = f.id_famille JOIN utilisateurs u ON f.id_chef_famille = u.id_user
    WHERE u.email = 'kouadio.ketsia@gmail.com' LIMIT 1;
    CALL sp_reserver_rendez_vous(v_creneau_id, v_membre_id, 'Consultation de suivi général', v_rdv_id);

    SELECT id_creneau INTO v_creneau_id FROM creneaux
    WHERE id_medecin = v_med_coulibaly AND date_creneau = '2026-12-18' AND heure_debut = '08:30' LIMIT 1;
    SELECT mf.id_membre INTO v_membre_id
    FROM membres_famille mf JOIN familles f ON mf.id_famille = f.id_famille JOIN utilisateurs u ON f.id_chef_famille = u.id_user
    WHERE u.email = 'kouakou.grace@gmail.com' LIMIT 1;
    CALL sp_reserver_rendez_vous(v_creneau_id, v_membre_id, 'Allergie cutanée saisonnière', v_rdv_id);

    SELECT id_creneau INTO v_creneau_id FROM creneaux
    WHERE id_medecin = v_med_anvo AND date_creneau = '2026-12-18' AND heure_debut = '15:00' LIMIT 1;
    SELECT mf.id_membre INTO v_membre_id
    FROM membres_famille mf JOIN familles f ON mf.id_famille = f.id_famille JOIN utilisateurs u ON f.id_chef_famille = u.id_user
    WHERE u.email = 'silue.gnenema@gmail.com' LIMIT 1;
    CALL sp_reserver_rendez_vous(v_creneau_id, v_membre_id, 'Contrôle général et conseils nutritionnels', v_rdv_id);
END $$;

