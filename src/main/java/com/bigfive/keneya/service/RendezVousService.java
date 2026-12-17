package com.bigfive.keneya.service;

import com.bigfive.keneya.controller.MedecinDashboardController.ConsultationJourItem;
import com.bigfive.keneya.controller.MedecinPlanningController.RdvPlanningItem;
import com.bigfive.keneya.controller.PatientDashboardController.RendezVousItem;
import com.bigfive.keneya.controller.PatientRendezVousController.RdvPatientItem;
import com.bigfive.keneya.dao.MedecinDAO;
import com.bigfive.keneya.dao.MedecinDAO.PatientChoix;
import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.MedecinChoix;
import com.bigfive.keneya.dao.PatientDAO.MembreChoix;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Couche métier pour la planification, la réservation, la clôture et l'annulation des rendez-vous.
 */
public class RendezVousService {

    private static final double TARIF_CONSULTATION_DEFAUT = 15000.0;

    private final MedecinDAO medecinDAO;
    private final PatientDAO patientDAO;

    public RendezVousService() {
        this(new MedecinDAO(), new PatientDAO());
    }

    public RendezVousService(MedecinDAO medecinDAO, PatientDAO patientDAO) {
        this.medecinDAO = medecinDAO;
        this.patientDAO = patientDAO;
    }

    // -------------------------------------------------------------------------
    // COTE MEDECIN
    // -------------------------------------------------------------------------

    public List<ConsultationJourItem> listerConsultationsDashboardMedecin(int idMedecin) throws SQLException {
        if (idMedecin <= 0) return List.of();
        return medecinDAO.listerConsultationsDashboard(idMedecin);
    }

    public List<RdvPlanningItem> listerPlanningMedecin(int idMedecin) throws SQLException {
        if (idMedecin <= 0) return List.of();
        return medecinDAO.listerPlanning(idMedecin);
    }

    public List<PatientChoix> listerPatientsDisponibles() throws SQLException {
        return medecinDAO.listerTousLesMembresPourCombo();
    }

    public int planifierRendezVousMedecin(int idMedecin, int idMembre, LocalDate date,
                                         LocalTime heureDebut, String motif) throws SQLException {
        if (idMedecin <= 0) throw new IllegalArgumentException("Médecin non identifié dans la session.");
        if (idMembre <= 0) throw new IllegalArgumentException("Veuillez sélectionner un patient.");
        LocalDate dateValide = (date != null) ? date : LocalDate.now();
        LocalTime heureValide = (heureDebut != null) ? heureDebut : LocalTime.of(10, 30);
        String motifValide = (motif == null || motif.isBlank()) ? "Consultation programmée" : motif.trim();

        return medecinDAO.planifierRendezVous(idMedecin, idMembre, dateValide, heureValide, motifValide);
    }

    public void cloturerRendezVous(int idRdv, String diagnostic, String notesMedicales) throws SQLException {
        if (idRdv <= 0) return;
        String diag = (diagnostic == null || diagnostic.isBlank()) ? "Consultation clôturée" : diagnostic.trim();
        String notes = (notesMedicales == null || notesMedicales.isBlank()) ? diag : notesMedicales.trim();
        medecinDAO.cloturerRendezVous(idRdv, diag, notes, TARIF_CONSULTATION_DEFAUT);
    }

    public void annulerRendezVous(int idRdv) throws SQLException {
        if (idRdv <= 0) return;
        medecinDAO.annulerRendezVous(idRdv);
    }

    // -------------------------------------------------------------------------
    // COTE PATIENT / FAMILLE
    // -------------------------------------------------------------------------

    public List<RendezVousItem> listerRdvDashboardPatient(int idFamille) throws SQLException {
        if (idFamille <= 0) return List.of();
        return patientDAO.listerRdvDashboard(idFamille);
    }

    public List<RdvPatientItem> listerRendezVousFamille(int idFamille) throws SQLException {
        if (idFamille <= 0) return List.of();
        return patientDAO.listerRendezVousFamille(idFamille);
    }

    public List<MembreChoix> listerMembresFamille(int idFamille) throws SQLException {
        if (idFamille <= 0) return List.of();
        return patientDAO.listerMembresFamilleCombo(idFamille);
    }

    public List<MedecinChoix> listerMedecinsValides() throws SQLException {
        return patientDAO.listerMedecinsValides();
    }

    public int reserverRendezVousPatient(MedecinChoix medecin, int idMembre, LocalDate date,
                                         LocalTime heureDebut, String motif) throws SQLException {
        if (medecin == null) throw new IllegalArgumentException("Veuillez choisir un praticien.");
        if (idMembre <= 0) throw new IllegalArgumentException("Veuillez choisir un membre du foyer.");
        LocalDate dateValide = (date != null) ? date : LocalDate.now().plusDays(1);
        if (dateValide.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Impossible de réserver un créneau dans le passé.");
        }
        LocalTime heureValide = (heureDebut != null) ? heureDebut : LocalTime.of(10, 30);
        String motifValide = (motif == null || motif.isBlank()) ? "Consultation" : motif.trim();

        return patientDAO.reserverRendezVous(medecin, idMembre, dateValide, heureValide, motifValide);
    }
}
