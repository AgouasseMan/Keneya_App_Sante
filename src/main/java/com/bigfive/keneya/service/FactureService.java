package com.bigfive.keneya.service;

import com.bigfive.keneya.controller.MedecinFacturationController.FactureMedecinItem;
import com.bigfive.keneya.controller.PatientFacturesController.FacturePatientItem;
import com.bigfive.keneya.dao.MedecinDAO;
import com.bigfive.keneya.dao.MedecinDAO.PatientChoix;
import com.bigfive.keneya.dao.MedecinDAO.ProfilMedecin;
import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.MembreChoix;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

/**
 * Couche métier pour l'émission, l'encaissement, le paiement et le calcul des KPI de facturation.
 */
public class FactureService {

    public record TotauxFactures(int montantAttente, int nbAttente, int montantPaye, int nbPaye) {}

    private final MedecinDAO medecinDAO;
    private final PatientDAO patientDAO;

    public FactureService() {
        this(new MedecinDAO(), new PatientDAO());
    }

    public FactureService(MedecinDAO medecinDAO, PatientDAO patientDAO) {
        this.medecinDAO = medecinDAO;
        this.patientDAO = patientDAO;
    }

    // -------------------------------------------------------------------------
    // COTE MEDECIN
    // -------------------------------------------------------------------------

    public List<FactureMedecinItem> listerFacturesMedecin(int idMedecin) throws SQLException {
        if (idMedecin <= 0) return List.of();
        return medecinDAO.listerFacturesMedecin(idMedecin);
    }

    public List<PatientChoix> listerPatientsFacturables() throws SQLException {
        return medecinDAO.listerTousLesMembresPourCombo();
    }

    public ProfilMedecin chargerProfilPraticien(int idMedecin) throws SQLException {
        return medecinDAO.chargerProfilMedecin(idMedecin);
    }

    public void emettreFacture(int idMedecin, int idMembre, String prestation, int quantite, int prixUnitaire) throws SQLException {
        if (idMedecin <= 0) throw new IllegalArgumentException("Médecin non identifié dans la session.");
        if (idMembre <= 0) throw new IllegalArgumentException("Veuillez sélectionner un patient.");
        String prestationValide = (prestation == null || prestation.isBlank()) ? "Consultation médicale" : prestation.trim();
        int qteValide = Math.max(1, quantite);
        int puValide = Math.max(0, prixUnitaire);
        medecinDAO.emettreFacture(idMedecin, idMembre, prestationValide, qteValide * puValide);
    }

    public void encaisserFactureMedecin(int idFacture) throws SQLException {
        if (idFacture <= 0) return;
        medecinDAO.encaisserFacture(idFacture);
    }

    public TotauxFactures calculerTotauxMedecin(List<FactureMedecinItem> factures) {
        int totalAttente = 0, countAttente = 0, totalPaye = 0, countPaye = 0;
        for (FactureMedecinItem f : factures) {
            if ("Payée".equalsIgnoreCase(f.getStatut())) {
                totalPaye += f.getMontantValeur();
                countPaye++;
            } else {
                totalAttente += f.getMontantValeur();
                countAttente++;
            }
        }
        return new TotauxFactures(totalAttente, countAttente, totalPaye, countPaye);
    }

    // -------------------------------------------------------------------------
    // COTE PATIENT / FAMILLE
    // -------------------------------------------------------------------------

    public List<MembreChoix> listerMembresFamille(int idFamille) throws SQLException {
        if (idFamille <= 0) return List.of();
        return patientDAO.listerMembresFamilleCombo(idFamille);
    }

    public List<FacturePatientItem> listerFacturesFamille(int idFamille) throws SQLException {
        if (idFamille <= 0) return List.of();
        return patientDAO.listerFacturesFamille(idFamille);
    }

    public void payerFacturePatient(int idFacture, String modePaiement) throws SQLException {
        if (idFacture <= 0) return;
        String modeValide = (modePaiement == null || modePaiement.isBlank()) ? "Wave" : modePaiement.trim();
        patientDAO.payerFacture(idFacture, modeValide);
    }

    public TotauxFactures calculerTotauxPatient(List<FacturePatientItem> factures) {
        int totalAttente = 0, countAttente = 0, totalPaye = 0, countPaye = 0;
        for (FacturePatientItem f : factures) {
            if ("Payée".equalsIgnoreCase(f.getStatut())) {
                totalPaye += f.getMontantValeur();
                countPaye++;
            } else {
                totalAttente += f.getMontantValeur();
                countAttente++;
            }
        }
        return new TotauxFactures(totalAttente, countAttente, totalPaye, countPaye);
    }

    public static String formaterFCFA(int montant) {
        return String.format(Locale.FRANCE, "%,d FCFA", montant)
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ');
    }
}
