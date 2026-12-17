package com.bigfive.keneya.service;

import com.bigfive.keneya.controller.PatientVaccinationsController.VaccinItem;
import com.bigfive.keneya.dao.PatientDAO;
import com.bigfive.keneya.dao.PatientDAO.MembreChoix;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Couche métier pour le suivi vaccinal du foyer familial.
 */
public class VaccinationService {

    private final PatientDAO patientDAO;

    public VaccinationService() {
        this(new PatientDAO());
    }

    public VaccinationService(PatientDAO patientDAO) {
        this.patientDAO = patientDAO;
    }

    public List<MembreChoix> listerMembresFamille(int idFamille) throws SQLException {
        if (idFamille <= 0) return List.of();
        return patientDAO.listerMembresFamilleCombo(idFamille);
    }

    public List<VaccinItem> listerVaccinationsFamille(int idFamille) throws SQLException {
        if (idFamille <= 0) return List.of();
        return patientDAO.listerVaccinationsFamille(idFamille);
    }

    public void ajouterVaccination(int idMembre, String nomVaccin, String dose) throws SQLException {
        if (idMembre <= 0) throw new IllegalArgumentException("Veuillez sélectionner un membre du foyer.");
        if (nomVaccin == null || nomVaccin.isBlank()) {
            throw new IllegalArgumentException("Le nom du vaccin est obligatoire.");
        }
        String doseValide = (dose == null || dose.isBlank()) ? "Dose 1" : dose.trim();
        patientDAO.ajouterVaccination(idMembre, nomVaccin.trim(), doseValide);
    }

    public void marquerVaccinFait(int idVaccin) throws SQLException {
        if (idVaccin <= 0) return;
        patientDAO.marquerVaccinFait(idVaccin);
    }

    public String evaluerStatutRappel(LocalDate dateRappel) {
        if (dateRappel == null) {
            return "A_JOUR";
        }
        long joursRestants = ChronoUnit.DAYS.between(LocalDate.now(), dateRappel);
        if (joursRestants < 0) {
            return "EN_RETARD";
        }
        if (joursRestants <= 30) {
            return "RAPPEL_PROCHE";
        }
        return "A_JOUR";
    }
}
