-- ============================================================================
-- PROJET KENEYA (V1.0) - GROUPE BIG FIVE
-- Jeu de données complet pour keneya_db :
--   - 5 administrateurs
--   - 3 familles (DIABAGATE, KOUAKOU, DE BLAISE)
--   - 10 patients individuels venant sans famille
--   - 6 médecins
-- ============================================================================

-- 1. Table utilisateurs (24 ligne(s) — mots de passe uniques au format NOM_NUMALEATOIRE)
INSERT INTO utilisateurs (id_user, nom, prenom, email, telephone, mot_de_passe, role, statut) VALUES
    (1, 'ADON', 'Loïc Otniel', 'adon.loic@keneya.ci', '+225 07 10 20 30 01', 'ADON_4829', 'ADMIN', 'ACTIF'),
    (2, 'ADOU', 'Kobenan Habbib Emmanuel', 'adou.kobenan@keneya.ci', '+225 07 10 20 30 02', 'ADOU_7391', 'ADMIN', 'ACTIF'),
    (3, 'AGAMAH', 'Kossi Mamadi Karl-Elvis', 'agamah.kossi@keneya.ci', '+225 07 10 20 30 03', 'AGAMAH_6154', 'ADMIN', 'ACTIF'),
    (4, 'AKRE', 'Agouasse Steve Mac Aurel', 'akre.agouasse@keneya.ci', '+225 07 10 20 30 04', 'AKRE_2947', 'ADMIN', 'ACTIF'),
    (5, 'ALLADAYE', 'Christian Tolidji Uriel', 'alladaye.christian@keneya.ci', '+225 07 10 20 30 05', 'ALLADAYE_8530', 'ADMIN', 'ACTIF'),
    -- 3 chefs de famille
    (6, 'DIABAGATE', 'Ilias Hassane', 'diabagate.ilias@gmail.com', '+225 05 40 50 60 01', 'DIABAGATE_5184', 'PATIENT', 'ACTIF'),
    (7, 'KOUAKOU', 'Grace Eliane', 'kouakou.grace@gmail.com', '+225 05 40 50 60 04', 'KOUAKOU_9362', 'PATIENT', 'ACTIF'),
    (8, 'DE BLAISE', 'N''da Ametchi Pierre-Jonathan', 'deblaise.nda@gmail.com', '+225 05 40 50 60 06', 'DEBLAISE_4715', 'PATIENT', 'ACTIF'),
    -- 10 patients individuels (sans famille)
    (9, 'KOUADIO', 'Ketsia Marie-Aude Affoua', 'kouadio.ketsia@gmail.com', '+225 05 40 50 60 02', 'KOUADIO_3174', 'PATIENT', 'ACTIF'),
    (10, 'OULAYE', 'Daple Evariste', 'oulaye.daple@gmail.com', '+225 05 40 50 60 03', 'OULAYE_6825', 'PATIENT', 'ACTIF'),
    (11, 'KADJO', 'Kadjo Joel Timothee', 'kadjo.kadjo@gmail.com', '+225 05 40 50 60 07', 'KADJO_4592', 'PATIENT', 'ACTIF'),
    (12, 'SILUE', 'Gnenema Aboubacar Kader', 'silue.gnenema@gmail.com', '+225 05 40 50 60 08', 'SILUE_8206', 'PATIENT', 'ACTIF'),
    (13, 'TAH', 'Guelasse Ariel Yohann Mondesir', 'tah.guelasse@gmail.com', '+225 05 40 50 60 09', 'TAH_1948', 'PATIENT', 'ACTIF'),
    (14, 'SERI', 'Zadje Ange Michael Emerson', 'seri.zadje@gmail.com', '+225 05 40 50 60 10', 'SERI_7631', 'PATIENT', 'ACTIF'),
    (15, 'N''DOLI', 'Moaye Marie Eunice Naomi', 'ndoli.moaye@gmail.com', '+225 05 40 50 60 11', 'NDOLI_5390', 'PATIENT', 'ACTIF'),
    (16, 'SEYNOU', 'Fatim', 'seynou.fatim@gmail.com', '+225 05 40 50 60 12', 'SEYNOU_2467', 'PATIENT', 'ACTIF'),
    (17, 'TAYE', 'Christ Emmanuel', 'taye.christ@gmail.com', '+225 05 40 50 60 13', 'TAYE_9013', 'PATIENT', 'ACTIF'),
    (18, 'OUATTARA', 'Pebargnana Nourdine', 'ouattara.pebargnana@gmail.com', '+225 05 40 50 60 14', 'OUATTARA_6481', 'PATIENT', 'ACTIF'),
    -- 6 médecins
    (19, 'DJOCROU', 'Romeo Chris Emmanuel', 'dr.djocrou.romeo@keneya.ci', '+225 01 70 80 90 01', 'DJOCROU_3842', 'MEDECIN', 'ACTIF'),
    (20, 'YAPO', 'Soukoule Cheick Oumar Jordan', 'dr.yapo.soukoule@keneya.ci', '+225 01 70 80 90 02', 'YAPO_6409', 'MEDECIN', 'ACTIF'),
    (21, 'COULIBALY', 'Tenena Louis Melvine', 'dr.coulibaly.tenena@keneya.ci', '+225 01 70 80 90 03', 'COULIBALY_1957', 'MEDECIN', 'ACTIF'),
    (22, 'ANVO', 'Amon Emeraude Murielle', 'dr.anvo.amon@keneya.ci', '+225 01 70 80 90 04', 'ANVO_8273', 'MEDECIN', 'ACTIF'),
    (23, 'N''CHO', 'N''chacou Chris-Roland Patrice', 'dr.ncho.nchacou@keneya.ci', '+225 01 70 80 90 05', 'NCHO_5628', 'MEDECIN', 'ACTIF'),
    (24, 'KONE', 'Bamba Salif', 'dr.kone.salif@keneya.ci', '+225 01 99 88 77 66', 'KONE_7046', 'MEDECIN', 'ACTIF');

-- 2. Table medecins (6 ligne(s))
INSERT INTO medecins (id_medecin, id_user, specialite, numero_ordre, clinique, ville, statut_validation) VALUES
    (1, 19, 'Cardiologie', 'ONMCI-2026-101', 'Polyclinique PISAM Cocody', 'Abidjan', 'VALIDE'),
    (2, 20, 'Gynécologie-Obstétrique', 'ONMCI-2026-102', 'Clinique Farah Marcory', 'Abidjan', 'VALIDE'),
    (3, 21, 'Dermatologie', 'ONMCI-2026-103', 'Polyclinique Internationale Sainte Anne-Marie', 'Abidjan', 'VALIDE'),
    (4, 22, 'Pédiatrie', 'ONMCI-2026-104', 'Clinique La Rochelle Plateau', 'Abidjan', 'VALIDE'),
    (5, 23, 'Médecine Générale', 'ONMCI-2026-105', 'Centre Médical Les Rosiers Angré', 'Abidjan', 'EN_ATTENTE'),
    (6, 24, 'Ophtalmologie', 'ONMCI-2026-999', 'Clinique Farah Marcory', 'Abidjan', 'REFUSE');

-- 3. Table familles (3 ligne(s) uniquement : DIABAGATE, KOUAKOU, DE BLAISE)
INSERT INTO familles (id_famille, nom_famille, id_chef_famille, id_medecin_referent) VALUES
    (1, 'Famille DIABAGATE', 6, 1),
    (2, 'Famille KOUAKOU', 7, 2),
    (3, 'Famille DE BLAISE', 8, 1);

-- 4. Table membres_famille (22 ligne(s) : 12 membres des 3 familles + 10 patients individuels sans famille)
INSERT INTO membres_famille (id_membre, id_famille, id_user, id_medecin_referent, nom, prenom, date_naissance, sexe, groupe_sanguin, lien_parente, allergies, antecedents) VALUES
    -- Membres des 3 familles
    (1, 1, 6, NULL, 'DIABAGATE', 'Ilias Hassane', '2005-03-14', 'M', 'O+', 'Chef de famille', 'Aucune allergie connue', 'Suivi tensionnel annuel'),
    (2, 1, NULL, NULL, 'DIABAGATE', 'Mariam', '2006-05-18', 'F', 'A+', 'Conjointe', 'Pénicilline', 'Asthme léger'),
    (3, 1, NULL, NULL, 'DIABAGATE', 'Aïcha', '2021-06-15', 'F', 'O+', 'Fille', 'Arachides', 'Néant'),
    (4, 1, NULL, NULL, 'DIABAGATE', 'Yanis', '2024-02-10', 'M', 'A+', 'Fils', 'Aucune', '[À SURVEILLER] Suivi croissance pédiatrique'),
    (5, 2, 7, NULL, 'KOUAKOU', 'Grace Eliane', '2006-01-19', 'F', 'O+', 'Chef de famille', 'Aucune', 'Suivi général annuel'),
    (6, 2, NULL, NULL, 'KOUAKOU', 'Jean-Marc', '2004-08-11', 'M', 'A+', 'Conjoint', 'Aucune', 'RAS'),
    (7, 2, NULL, NULL, 'KOUAKOU', 'Chloé', '2022-04-09', 'F', 'O+', 'Fille', 'Pollen', 'Rhinite allergique légère'),
    (8, 2, NULL, NULL, 'KOUAKOU', 'Ethan', '2025-01-20', 'M', 'A+', 'Fils', 'Aucune', 'Néant'),
    (9, 3, 8, NULL, 'DE BLAISE', 'N''da Ametchi Pierre-Jonathan', '2004-06-12', 'M', 'A-', 'Chef de famille', 'Aucune', 'Suivi cardiovasculaire annuel'),
    (10, 3, NULL, NULL, 'DE BLAISE', 'Clarisse', '2005-11-28', 'F', 'O+', 'Conjointe', 'Aspirine', 'RAS'),
    (11, 3, NULL, NULL, 'DE BLAISE', 'Maëlys', '2021-09-14', 'F', 'A-', 'Fille', 'Aucune', 'Néant'),
    (12, 3, NULL, NULL, 'DE BLAISE', 'Noah', '2024-07-03', 'M', 'O+', 'Fils', 'Aucune', 'Suivi pédiatrique régulier'),
    -- 10 patients individuels (id_famille = NULL) suivis directement par un médecin référent
    (13, NULL, 9, 1, 'KOUADIO', 'Ketsia Marie-Aude Affoua', '2006-07-22', 'F', 'A+', 'Patient individuel', 'Aucune', '[À SURVEILLER] Tachycardie sinusale modérée'),
    (14, NULL, 10, 2, 'OULAYE', 'Daple Evariste', '2004-11-05', 'M', 'B+', 'Patient individuel', 'Aucune', 'Suivi général annuel'),
    (15, NULL, 11, 3, 'KADJO', 'Kadjo Joel Timothee', '2005-12-03', 'M', 'O+', 'Patient individuel', 'Sulfamides', 'Eczéma atopique léger'),
    (16, NULL, 12, 4, 'SILUE', 'Gnenema Aboubacar Kader', '2004-08-25', 'M', 'B+', 'Patient individuel', 'Aucune', 'RAS'),
    (17, NULL, 13, 1, 'TAH', 'Guelasse Ariel Yohann Mondesir', '2005-02-17', 'M', 'A+', 'Patient individuel', 'Aucune', 'Bilan cardiovasculaire sportif'),
    (18, NULL, 14, 2, 'SERI', 'Zadje Ange Michael Emerson', '2005-10-08', 'M', 'O-', 'Patient individuel', 'Aucune', 'RAS'),
    (19, NULL, 15, 3, 'N''DOLI', 'Moaye Marie Eunice Naomi', '2006-04-29', 'F', 'B-', 'Patient individuel', 'Nickel', '[À SURVEILLER] Dermatite de contact'),
    (20, NULL, 16, 4, 'SEYNOU', 'Fatim', '2006-08-11', 'F', 'O+', 'Patient individuel', 'Aucune', 'RAS'),
    (21, NULL, 17, 1, 'TAYE', 'Christ Emmanuel', '2005-05-21', 'M', 'A+', 'Patient individuel', 'Aucune', 'Suivi tensionnel'),
    (22, NULL, 18, 3, 'OUATTARA', 'Pebargnana Nourdine', '2004-09-16', 'M', 'B+', 'Patient individuel', 'Poussière', 'Urticaire saisonnière');

-- 5. Table creneaux (25 ligne(s))
INSERT INTO creneaux (id_creneau, id_medecin, date_creneau, heure_debut, heure_fin, clinique, statut) VALUES
    (1, 1, '2026-12-17', '08:30:00', '09:00:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (2, 1, '2026-12-17', '09:30:00', '10:00:00', 'Polyclinique PISAM Cocody', 'OUVERT'),
    (3, 1, '2026-12-18', '14:00:00', '14:30:00', 'Polyclinique PISAM Cocody', 'OUVERT'),
    (4, 2, '2026-12-17', '10:00:00', '10:30:00', 'Clinique Farah Marcory', 'RESERVE'),
    (5, 2, '2026-12-18', '11:00:00', '11:30:00', 'Clinique Farah Marcory', 'OUVERT'),
    (6, 2, '2026-12-21', '09:00:00', '09:30:00', 'Clinique Farah Marcory', 'OUVERT'),
    (7, 3, '2026-12-18', '08:30:00', '09:00:00', 'Polyclinique Internationale Sainte Anne-Marie', 'RESERVE'),
    (8, 3, '2026-12-19', '10:30:00', '11:00:00', 'Polyclinique Internationale Sainte Anne-Marie', 'OUVERT'),
    (9, 4, '2026-12-18', '15:00:00', '15:30:00', 'Clinique La Rochelle Plateau', 'RESERVE'),
    (10, 4, '2026-12-21', '10:00:00', '10:30:00', 'Clinique La Rochelle Plateau', 'OUVERT'),
    (11, 1, '2026-12-10', '09:00:00', '09:30:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (12, 1, '2026-12-14', '11:00:00', '11:30:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (13, 2, '2026-12-15', '14:30:00', '15:00:00', 'Clinique Farah Marcory', 'RESERVE'),
    (14, 1, '2026-12-16', '16:00:00', '16:30:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (15, 4, '2026-12-16', '10:00:00', '10:30:00', 'Clinique La Rochelle Plateau', 'RESERVE'),
    (16, 1, '2026-12-17', '10:30:00', '11:00:00', 'Polyclinique PISAM Cocody', 'OUVERT'),
    (17, 1, '2026-12-17', '15:00:00', '15:30:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (18, 1, '2026-12-19', '09:30:00', '10:00:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (19, 1, '2026-12-20', '11:30:00', '12:00:00', 'Polyclinique PISAM Cocody', 'OUVERT'),
    (20, 1, '2026-12-19', '14:00:00', '14:30:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (21, 3, '2026-12-19', '15:00:00', '15:30:00', 'Polyclinique Internationale Sainte Anne-Marie', 'RESERVE'),
    (22, 4, '2026-12-20', '09:00:00', '09:30:00', 'Clinique La Rochelle Plateau', 'RESERVE'),
    (23, 1, '2026-12-13', '10:00:00', '10:30:00', 'Polyclinique PISAM Cocody', 'RESERVE'),
    (24, 2, '2026-12-14', '15:00:00', '15:30:00', 'Clinique Farah Marcory', 'RESERVE'),
    (25, 3, '2026-12-15', '11:00:00', '11:30:00', 'Polyclinique Internationale Sainte Anne-Marie', 'RESERVE');

-- 6. Table rendez_vous (19 ligne(s) — familles et patients individuels)
INSERT INTO rendez_vous (id_rdv, id_creneau, id_membre, motif, diagnostic, notes_medicales, statut) VALUES
    (1, 1, 1, 'Bilan cardiovasculaire annuel', NULL, NULL, 'CONFIRME'),
    (2, 4, 5, 'Consultation de suivi général', NULL, NULL, 'CONFIRME'),
    (3, 7, 5, 'Allergie cutanée saisonnière', NULL, NULL, 'CONFIRME'),
    (4, 9, 8, 'Contrôle général et conseils nutritionnels', NULL, NULL, 'CONFIRME'),
    (5, 11, 3, 'Fièvre persistante et contrôle pédiatrique', 'Angine virale bénigne', 'Paracétamol sirop 500mg : 1 dose 3x/jour pendant 5 jours ; Sérum physiologique : 2 lavages/jour | Constantes : Poids 17 kg · T° 38,2 °C | Contrôle : Dans 7 jours si fièvre', 'TERMINE'),
    (6, 12, 1, 'Bilan cardiaque et électrocardiogramme', 'ECG normal · Bonne aptitude', 'Bilan cardiovasculaire complet satisfaisant · Activité physique régulière recommandée | Constantes : TA 12/8 · FC 72 bpm · Poids 74 kg | Contrôle : Dans 6 mois', 'TERMINE'),
    (7, 13, 2, 'Consultation prénatale et bilan sanguin', 'Suivi prénatal satisfaisant', 'Acide folique 5mg : 1 comprimé/jour pendant 30 jours ; Bilan sanguin NFS prescrit | Constantes : TA 11/7 · SpO2 99% | Contrôle : 15/01/2027', 'TERMINE'),
    (8, 14, 9, 'Palpitations passagères et fatigue', 'Tachycardie sinusale modérée liée au stress', 'Magnésium B6 : 2 comprimés/jour pendant 15 jours ; Repos et hydratation | Constantes : TA 12/7 · FC 88 bpm | Contrôle : Dans 15 jours', 'TERMINE'),
    (9, 15, 4, 'Visite pédiatrique des 2 ans', 'Développement psychomoteur normal', 'Vitamine D3 : 2 gouttes/jour pendant 1 mois ; Mise à jour rappel DTP | Constantes : Poids 12,4 kg · Taille 87 cm | Contrôle : Dans 3 mois', 'TERMINE'),
    (10, 16, 2, 'Contrôle respiratoire et asthme', NULL, NULL, 'ANNULE'),
    (11, 17, 10, 'Douleur thoracique à l''effort', NULL, NULL, 'CONFIRME'),
    (12, 18, 4, 'Suivi cardiologique pédiatrique', NULL, NULL, 'CONFIRME'),
    (13, 19, 1, 'Renouvellement ordonnance sport', NULL, NULL, 'ANNULE'),
    -- Rendez-vous des patients individuels
    (14, 20, 13, 'Contrôle tachycardie et tension artérielle', NULL, NULL, 'CONFIRME'),
    (15, 21, 15, 'Suivi eczéma atopique', NULL, NULL, 'CONFIRME'),
    (16, 22, 16, 'Bilan de santé général annuel', NULL, NULL, 'CONFIRME'),
    (17, 23, 13, 'Palpitations et fatigue passagère', 'Tachycardie sinusale modérée', 'Magnésium B6 : 2 comprimés/jour pendant 15 jours ; Repos et hydratation | Constantes : TA 12/7 · FC 88 bpm | Contrôle : Dans 15 jours', 'TERMINE'),
    (18, 24, 14, 'Douleurs lombaires après effort', 'Lombalgie mécanique bénigne', 'Paracétamol 1g : 1 comprimé 3x/jour pendant 5 jours si douleur | Constantes : TA 12/8 · Poids 71 kg | Contrôle : Si persistance', 'TERMINE'),
    (19, 25, 22, 'Éruption cutanée allergique', 'Urticaire allergique saisonnière', 'Cétirizine 10mg : 1 comprimé/soir pendant 10 jours | Constantes : TA 11/7 · SpO2 99% | Contrôle : Dans 10 jours', 'TERMINE');

-- 7. Table factures (8 ligne(s))
INSERT INTO factures (id_facture, id_rdv, numero_facture, montant, statut_paiement, mode_paiement, date_paiement) VALUES
    (1, 5, 'FAC-2026-0005', 15000.00, 'PAYEE', 'Wave', '2026-12-17 00:00:00'),
    (2, 6, 'FAC-2026-0006', 25000.00, 'PAYEE', 'Orange Money', '2026-12-17 00:00:00'),
    (3, 7, 'FAC-2026-0007', 20000.00, 'A_PAYER', NULL, NULL),
    (4, 8, 'FAC-2026-0008', 18000.00, 'A_PAYER', NULL, NULL),
    (5, 9, 'FAC-2026-0009', 15000.00, 'A_PAYER', NULL, NULL),
    (6, 17, 'FAC-2026-0017', 20000.00, 'A_PAYER', NULL, NULL),
    (7, 18, 'FAC-2026-0018', 15000.00, 'PAYEE', 'Wave', '2026-12-16 00:00:00'),
    (8, 19, 'FAC-2026-0019', 18000.00, 'A_PAYER', NULL, NULL);

-- 8. Table vaccinations (13 ligne(s) — 3 familles + patients individuels)
INSERT INTO vaccinations (id_vaccin, id_membre, nom_vaccin, dose, numero_lot, date_administration, date_prochain_rappel, professionnel_sante, statut) VALUES
    (1, 1, 'Fièvre Jaune (Stamaril)', 'Dose unique', 'LOT-FJ-2021-42', '2024-06-30', NULL, 'Dr. Romeo DJOCROU', 'A_JOUR'),
    (2, 2, 'Hépatite B', 'Dose 2', 'LOT-HB-2025-19', '2026-06-20', '2027-01-01', 'Dr. Soukoule YAPO', 'RAPPEL_PROCHE'),
    (3, 3, 'ROR (Rougeole-Oreillons-Rubéole)', 'Dose 1', 'LOT-ROR-2023-07', '2025-12-17', '2026-12-22', 'Dr. Amon ANVO', 'RAPPEL_PROCHE'),
    (4, 4, 'DTCoq-Polio-Hib', 'Dose 2', 'LOT-DTP-2025-33', '2026-08-19', '2026-12-14', 'Dr. Amon ANVO', 'EN_RETARD'),
    (5, 4, 'BCG', 'Dose unique', 'LOT-BCG-2024-01', '2025-04-26', NULL, 'Dr. Amon ANVO', 'A_JOUR'),
    (6, 7, 'ROR (Rougeole-Oreillons-Rubéole)', 'Dose 1', 'LOT-ROR-2024-11', '2024-05-10', '2026-12-25', 'Dr. Amon ANVO', 'RAPPEL_PROCHE'),
    (7, 8, 'DTCoq-Polio-Hib', 'Dose 1', 'LOT-DTP-2025-44', '2025-06-15', NULL, 'Dr. Amon ANVO', 'A_JOUR'),
    (8, 11, 'Fièvre Jaune (Stamaril)', 'Dose unique', 'LOT-FJ-2023-18', '2023-10-05', NULL, 'Dr. Romeo DJOCROU', 'A_JOUR'),
    (9, 12, 'Pentavalent', 'Dose 2', 'LOT-PNT-2025-27', '2025-11-20', '2026-12-21', 'Dr. Amon ANVO', 'RAPPEL_PROCHE'),
    (10, 13, 'Fièvre Jaune (Stamaril)', 'Dose unique', 'LOT-FJ-2024-09', '2024-09-12', NULL, 'Dr. Romeo DJOCROU', 'A_JOUR'),
    (11, 14, 'Hépatite B', 'Dose 2', 'LOT-HB-2025-41', '2026-05-10', '2026-12-28', 'Dr. Soukoule YAPO', 'RAPPEL_PROCHE'),
    (12, 16, 'Tétanos-Diphtérie', 'Rappel', 'LOT-TD-2025-15', '2025-03-18', NULL, 'Dr. Amon ANVO', 'A_JOUR'),
    (13, 22, 'Méningocoque ACYW', 'Dose unique', 'LOT-MEN-2026-04', '2026-02-14', NULL, 'Dr. Tenena COULIBALY', 'A_JOUR');

-- 9. Table documents_medicaux (9 ligne(s) — familles et patients individuels)
INSERT INTO documents_medicaux (id_document, id_famille, id_membre, nom_document, type_document, date_ajout, auteur, contenu_apercu, chemin_local) VALUES
    (1, 1, 1, 'Bilan_Cardiaque_Ilias_2026.pdf', 'Compte rendu', '2026-12-14', 'Dr. Romeo DJOCROU', 'Compte rendu ECG de repos et d''effort : rythme sinusal régulier, aucune anomalie de repolarisation.', NULL),
    (2, 1, 2, 'Resultat_NFS_Mariam_2026.pdf', 'Résultat d''analyse', '2026-12-15', 'Laboratoire PISAM Cocody', 'Hémoglobine : 12,8 g/dL · Leucocytes : 6 800/mm³ · Plaquettes : 245 000/mm³. Bilan normal.', NULL),
    (3, 1, 3, 'Certificat_Aptitude_Aicha.pdf', 'Certificat médical', '2026-12-12', 'Dr. Amon ANVO', 'Certificat médical de bonne santé et d''aptitude à la vie scolaire pour Aïcha DIABAGATE.', NULL),
    (4, 1, 4, 'Courbe_Croissance_Yanis.pdf', 'Compte rendu', '2026-12-16', 'Dr. Amon ANVO', 'Suivi staturo-pondéral pédiatrique : croissance régulière dans les courbes de référence OMS.', NULL),
    (5, 2, 5, 'Bilan_Allergologie_Grace_2026.pdf', 'Résultat d''analyse', '2026-12-15', 'Dr. Tenena COULIBALY', 'Tests cutanés allergologiques réalisés pour Grace KOUAKOU : sensibilité saisonnière légère.', NULL),
    (6, 3, 9, 'Bilan_Cardio_Pierre_2026.pdf', 'Compte rendu', '2026-12-16', 'Dr. Romeo DJOCROU', 'Bilan cardiovasculaire préventif annuel normal pour Pierre-Jonathan DE BLAISE.', NULL),
    (7, NULL, 13, 'ECG_Ketsia_Kouadio_2026.pdf', 'Compte rendu', '2026-12-13', 'Dr. Romeo DJOCROU', 'Électrocardiogramme de repos : tachycardie sinusale modérée à surveiller.', NULL),
    (8, NULL, 14, 'Radio_Lombaire_Oulaye_2026.pdf', 'Résultat d''analyse', '2026-12-14', 'Clinique Farah Marcory', 'Radiographie lombaire normale sans anomalie discale significative.', NULL),
    (9, NULL, 22, 'Bilan_Cutane_Ouattara_2026.pdf', 'Compte rendu', '2026-12-15', 'Dr. Tenena COULIBALY', 'Consultation dermatologique : sensibilité allergique saisonnière confirmée.', NULL);

-- 10. Table specialites (5 ligne(s))
INSERT INTO specialites (id_specialite, nom, description, statut) VALUES
    (1, 'Médecine Générale', 'Soins primaires, suivi familial et orientation', 'Actif'),
    (2, 'Pédiatrie', 'Suivi médical des nourrissons, enfants et adolescents', 'Actif'),
    (3, 'Cardiologie', 'Prévention et traitement des maladies cardiovasculaires', 'Actif'),
    (4, 'Gynécologie-Obstétrique', 'Santé féminine, suivi de grossesse et maternité', 'Actif'),
    (5, 'Dermatologie', 'Pathologies cutanées, allergies et soins dermatologiques', 'Actif');

-- 11. Table cliniques (5 ligne(s))
INSERT INTO cliniques (id_clinique, nom, ville, commune, adresse, telephone, statut) VALUES
    (1, 'Polyclinique PISAM Cocody', 'Abidjan', 'Cocody', 'Boulevard Latrille', '+225 27 22 48 31 31', 'Actif'),
    (2, 'Clinique Farah Marcory', 'Abidjan', 'Marcory', 'Boulevard Giscard d''Estaing', '+225 27 21 75 50 00', 'Actif'),
    (3, 'Polyclinique Internationale Sainte Anne-Marie', 'Abidjan', 'Cocody', 'Avenue Joseph Blohorn', '+225 27 22 48 31 00', 'Actif'),
    (4, 'Clinique La Rochelle Plateau', 'Abidjan', 'Plateau', 'Avenue Chardy', '+225 27 20 21 44 00', 'Actif'),
    (5, 'Centre Médical Les Rosiers Angré', 'Abidjan', 'Cocody', 'Angré 8e Tranche', '+225 27 22 50 18 18', 'Actif');

-- 12. Table parametres_plateforme (6 ligne(s))
INSERT INTO parametres_plateforme (cle, valeur) VALUES
    ('plateforme.nom', 'KENEYA — Gestion Médicale Familiale'),
    ('plateforme.support_email', 'support@keneya.ci'),
    ('plateforme.fuseau', 'Côte d''Ivoire (UTC+0)'),
    ('notif.validation_medecin', 'true'),
    ('notif.rapport_hebdo', 'true'),
    ('notif.echec_sauvegarde', 'true');

-- 13. Table sauvegardes_historique (2 ligne(s))
INSERT INTO sauvegardes_historique (id_sauvegarde, date_sauvegarde, type_sauvegarde, duree, taille, etat) VALUES
    (1, '15/12/2026 · 02h00', 'Complète', '4 min 12 s', '2,4 Go', 'Validé'),
    (2, '17/12/2026 · 02h00', 'Automatique', '3 min 45 s', '2,5 Go', 'Validé');

-- Réinitialisation des séquences (AUTO_INCREMENT / SERIAL)
SELECT pg_catalog.setval('cliniques_id_clinique_seq', 5, true);
SELECT pg_catalog.setval('creneaux_id_creneau_seq', 25, true);
SELECT pg_catalog.setval('documents_medicaux_id_document_seq', 9, true);
SELECT pg_catalog.setval('factures_id_facture_seq', 8, true);
SELECT pg_catalog.setval('familles_id_famille_seq', 3, true);
SELECT pg_catalog.setval('medecins_id_medecin_seq', 6, true);
SELECT pg_catalog.setval('membres_famille_id_membre_seq', 22, true);
SELECT pg_catalog.setval('rendez_vous_id_rdv_seq', 19, true);
SELECT pg_catalog.setval('sauvegardes_historique_id_sauvegarde_seq', 2, true);
SELECT pg_catalog.setval('specialites_id_specialite_seq', 5, true);
SELECT pg_catalog.setval('utilisateurs_id_user_seq', 24, true);
SELECT pg_catalog.setval('vaccinations_id_vaccin_seq', 13, true);
