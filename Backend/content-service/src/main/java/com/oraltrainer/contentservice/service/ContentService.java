package com.oraltrainer.contentservice.service;

import com.oraltrainer.contentservice.entity.*;
import com.oraltrainer.contentservice.exception.ResourceNotFoundException;
import com.oraltrainer.contentservice.repository.CertificationRepository;
import com.oraltrainer.contentservice.repository.ExerciceRepository;
import com.oraltrainer.contentservice.repository.GrilleEvaluationRepository;
import com.oraltrainer.contentservice.repository.SujetOralRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service métier centralisant le CRUD et les règles de gestion du catalogue pédagogique.
 */
@Service
@Transactional
public class ContentService {

    private final CertificationRepository certificationRepository;
    private final SujetOralRepository sujetRepository;
    private final ExerciceRepository exerciceRepository;
    private final GrilleEvaluationRepository grilleRepository;

    public ContentService(
            CertificationRepository certificationRepository,
            SujetOralRepository sujetRepository,
            ExerciceRepository exerciceRepository,
            GrilleEvaluationRepository grilleRepository
    ) {
        this.certificationRepository = certificationRepository;
        this.sujetRepository = sujetRepository;
        this.exerciceRepository = exerciceRepository;
        this.grilleRepository = grilleRepository;
    }

    // --- Grilles d'évaluation ---

    @Transactional(readOnly = true)
    public List<GrilleEvaluation> findAllRubrics() {
        return grilleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public GrilleEvaluation findRubricById(Long id) {
        return grilleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grille d'évaluation introuvable : id=" + id));
    }

    public GrilleEvaluation createRubric(GrilleEvaluation grille) {
        validateRubricWeights(grille.getCriteres());
        grille.replaceCriteres(grille.getCriteres());
        return grilleRepository.save(grille);
    }

    public GrilleEvaluation updateRubric(Long id, GrilleEvaluation updated) {
        GrilleEvaluation existing = findRubricById(id);
        validateRubricWeights(updated.getCriteres());
        existing.setNom(updated.getNom());
        existing.setNiveau(updated.getNiveau());
        existing.replaceCriteres(updated.getCriteres());
        return grilleRepository.save(existing);
    }

    public void deleteRubric(Long id) {
        GrilleEvaluation existing = findRubricById(id);
        grilleRepository.delete(existing);
    }

    private void validateRubricWeights(List<CritereEvaluation> criteres) {
        if (criteres == null || criteres.isEmpty()) {
            return;
        }
        double sum = criteres.stream().mapToDouble(CritereEvaluation::getPonderation).sum();
        if (Math.abs(sum - 100.0) > 0.01) {
            throw new IllegalArgumentException("La somme des pondérations d'une grille doit valoir 100 % (actuel : " + sum + " %)");
        }
    }

    // --- Certifications ---

    @Transactional(readOnly = true)
    public List<Certification> findAllCertifications() {
        return certificationRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Certification findCertificationById(Long id) {
        return certificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Certification introuvable : id=" + id));
    }

    public Certification createCertification(Certification cert) {
        if (certificationRepository.existsByCode(cert.getCode())) {
            throw new IllegalStateException("Une certification avec le code '" + cert.getCode() + "' existe déjà");
        }
        cert.setGrille(resolveRubric(cert.getGrille()));
        return certificationRepository.save(cert);
    }

    public Certification updateCertification(Long id, Certification updated) {
        Certification existing = findCertificationById(id);
        certificationRepository.findByCode(updated.getCode())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalStateException("Code certification déjà utilisé : " + updated.getCode());
                });
        existing.setCode(updated.getCode());
        existing.setLibelle(updated.getLibelle());
        existing.setLangue(updated.getLangue());
        existing.setNiveauCible(updated.getNiveauCible());
        existing.setNiveauMinimalAttestation(updated.getNiveauMinimalAttestation());
        existing.setNbEpreuvesRequises(updated.getNbEpreuvesRequises());
        existing.setGrille(resolveRubric(updated.getGrille()));
        return certificationRepository.save(existing);
    }

    public void deleteCertification(Long id) {
        Certification existing = findCertificationById(id);
        certificationRepository.delete(existing);
    }

    // --- Sujets oraux ---

    @Transactional(readOnly = true)
    public List<SujetOral> findSubjects(Long certificationId, StatutPublication statut) {
        if (certificationId != null && statut != null) {
            return sujetRepository.findByCertificationIdAndStatut(certificationId, statut);
        }
        if (certificationId != null) {
            return sujetRepository.findByCertificationId(certificationId);
        }
        if (statut != null) {
            return sujetRepository.findByStatut(statut);
        }
        return sujetRepository.findAll();
    }

    @Transactional(readOnly = true)
    public SujetOral findSubjectById(Long id) {
        return sujetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sujet oral introuvable : id=" + id));
    }

    public SujetOral createSubject(SujetOral sujet) {
        sujet.setCertification(resolveCertification(sujet.getCertification()));
        if (sujet.getStatut() == null) {
            sujet.setStatut(StatutPublication.BROUILLON);
        }
        return sujetRepository.save(sujet);
    }

    public SujetOral updateSubject(Long id, SujetOral updated) {
        SujetOral existing = findSubjectById(id);
        existing.setTitre(updated.getTitre());
        existing.setTheme(updated.getTheme());
        existing.setConsigne(updated.getConsigne());
        existing.setDureePreparationSec(updated.getDureePreparationSec());
        if (updated.getStatut() != null) {
            existing.setStatut(updated.getStatut());
        }
        if (updated.getCertification() != null) {
            existing.setCertification(resolveCertification(updated.getCertification()));
        }
        return sujetRepository.save(existing);
    }

    public SujetOral changeSubjectStatus(Long id, StatutPublication statut) {
        SujetOral existing = findSubjectById(id);
        existing.setStatut(statut);
        return sujetRepository.save(existing);
    }

    public void deleteSubject(Long id) {
        SujetOral existing = findSubjectById(id);
        sujetRepository.delete(existing);
    }

    // --- Exercices ---

    @Transactional(readOnly = true)
    public List<Exercice> findExercises(List<String> tags, NiveauCECRL niveau, StatutPublication statut) {
        return exerciceRepository.findAll().stream()
                .filter(ex -> niveau == null || ex.getNiveau() == niveau)
                .filter(ex -> statut == null || ex.getStatut() == statut)
                .filter(ex -> tags == null || tags.isEmpty() || ex.getTags().stream().anyMatch(tags::contains))
                .toList();
    }

    @Transactional(readOnly = true)
    public Exercice findExerciseById(Long id) {
        return exerciceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exercice introuvable : id=" + id));
    }

    public Exercice createExercise(Exercice ex) {
        ex.setSujet(resolveSubject(ex.getSujet()));
        ex.setGrille(resolveRubric(ex.getGrille()));
        if (ex.getStatut() == null) {
            ex.setStatut(StatutPublication.BROUILLON);
        }
        return exerciceRepository.save(ex);
    }

    public Exercice updateExercise(Long id, Exercice updated) {
        Exercice existing = findExerciseById(id);
        existing.setTitre(updated.getTitre());
        existing.setConsigne(updated.getConsigne());
        existing.setType(updated.getType());
        existing.setNiveau(updated.getNiveau());
        existing.setTags(updated.getTags());
        if (updated.getStatut() != null) {
            existing.setStatut(updated.getStatut());
        }
        if (updated.getSujet() != null) {
            existing.setSujet(resolveSubject(updated.getSujet()));
        }
        if (updated.getGrille() != null) {
            existing.setGrille(resolveRubric(updated.getGrille()));
        }
        return exerciceRepository.save(existing);
    }

    public Exercice changeExerciseStatus(Long id, StatutPublication statut) {
        Exercice existing = findExerciseById(id);
        existing.setStatut(statut);
        return exerciceRepository.save(existing);
    }

    public void deleteExercise(Long id) {
        Exercice existing = findExerciseById(id);
        exerciceRepository.delete(existing);
    }

    private GrilleEvaluation resolveRubric(GrilleEvaluation grille) {
        return (grille != null && grille.getId() != null) ? findRubricById(grille.getId()) : null;
    }

    private Certification resolveCertification(Certification cert) {
        return (cert != null && cert.getId() != null) ? findCertificationById(cert.getId()) : null;
    }

    private SujetOral resolveSubject(SujetOral sujet) {
        return (sujet != null && sujet.getId() != null) ? findSubjectById(sujet.getId()) : null;
    }
}
