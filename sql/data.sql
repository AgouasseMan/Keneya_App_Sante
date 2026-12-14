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
