package com.oraltrainer.contentservice.service;

import com.oraltrainer.contentservice.clientfeign.SimulationClient;
import com.oraltrainer.contentservice.dto.CertificationUpdateRequest;
import com.oraltrainer.contentservice.dto.ExerciceUpdateRequest;
import com.oraltrainer.contentservice.dto.GrilleUpdateRequest;
import com.oraltrainer.contentservice.dto.SujetOralUpdateRequest;
import com.oraltrainer.contentservice.entity.*;
import com.oraltrainer.contentservice.exception.ResourceNotFoundException;
import com.oraltrainer.contentservice.producer.ContentProducer;
import com.oraltrainer.contentservice.repository.CertificationRepository;
import com.oraltrainer.contentservice.repository.ExerciceRepository;
import com.oraltrainer.contentservice.repository.GrilleEvaluationRepository;
import com.oraltrainer.contentservice.repository.SujetOralRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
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
    private final ContentProducer contentProducer;
    private final SimulationClient simulationClient;

    public ContentService(
            CertificationRepository certificationRepository,
            SujetOralRepository sujetRepository,
            ExerciceRepository exerciceRepository,
            GrilleEvaluationRepository grilleRepository,
            ContentProducer contentProducer,
            SimulationClient simulationClient
    ) {
        this.certificationRepository = certificationRepository;
        this.sujetRepository = sujetRepository;
        this.exerciceRepository = exerciceRepository;
        this.grilleRepository = grilleRepository;
        this.contentProducer = contentProducer;
        this.simulationClient = simulationClient;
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
        grille.setId(null);
        return grilleRepository.save(grille);
    }

    public GrilleEvaluation updateRubric(Long id, GrilleUpdateRequest updated) {
        GrilleEvaluation existing = findRubricById(id);
        existing.setNom(updated.nom());
        existing.setNiveau(updated.niveau());
        if (updated.criteres() != null) {
            validateRubricWeights(updated.criteres());
            existing.replaceCriteres(updated.criteres());
        }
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
        cert.setId(null);
        cert.setGrille(resolveRubric(cert.getGrille()));
        return certificationRepository.save(cert);
    }

    public Certification updateCertification(Long id, CertificationUpdateRequest updated) {
        Certification existing = findCertificationById(id);
        certificationRepository.findByCode(updated.code())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalStateException("Code certification déjà utilisé : " + updated.code());
                });
        existing.setCode(updated.code());
        existing.setLibelle(updated.libelle());
        existing.setLangue(updated.langue());
        existing.setNiveauCible(updated.niveauCible());
        existing.setNiveauMinimalAttestation(updated.niveauMinimalAttestation());
        if (updated.nbEpreuvesRequises() != null) {
            existing.setNbEpreuvesRequises(updated.nbEpreuvesRequises());
        }
        if (updated.grille() != null) {
            existing.setGrille(resolveRubric(updated.grille()));
        }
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
        sujet.setId(null);
        sujet.setCertification(resolveCertification(sujet.getCertification()));
        if (sujet.getStatut() == null) {
            sujet.setStatut(StatutPublication.BROUILLON);
        }
        return enregistrer(sujet, null);
    }

    public SujetOral updateSubject(Long id, SujetOralUpdateRequest updated) {
        SujetOral existing = findSubjectById(id);
        StatutPublication avant = existing.getStatut();
        existing.setTitre(updated.titre());
        if (updated.theme() != null) {
            existing.setTheme(updated.theme());
        }
        if (updated.consigne() != null) {
            existing.setConsigne(updated.consigne());
        }
        if (updated.dureePreparationSec() != null) {
            existing.setDureePreparationSec(updated.dureePreparationSec());
        }
        if (updated.statut() != null) {
            existing.setStatut(updated.statut());
        }
        if (updated.certification() != null) {
            existing.setCertification(resolveCertification(updated.certification()));
        }
        return enregistrer(existing, avant);
    }

    public SujetOral changeSubjectStatus(Long id, StatutPublication statut) {
        SujetOral existing = findSubjectById(id);
        StatutPublication avant = existing.getStatut();
        existing.setStatut(statut);
        return enregistrer(existing, avant);
    }

    /** Un sujet déjà utilisé ne se supprime pas : l'examen de l'élève ne pourrait plus s'ouvrir. */
    public void deleteSubject(Long id) {
        SujetOral existing = findSubjectById(id);
        long examens = simulationClient.getSubjectUsage(id).nbExamens();
        if (examens > 0) {
            throw new IllegalStateException("Ce sujet est utilisé par " + examens
                    + " examen(s) blanc(s) : archivez-le au lieu de le supprimer");
        }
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
        ex.setId(null);
        ex.setSujet(resolveSubject(ex.getSujet()));
        ex.setGrille(resolveRubric(ex.getGrille()));
        if (ex.getStatut() == null) {
            ex.setStatut(StatutPublication.BROUILLON);
        }
        return enregistrer(ex, null);
    }

    public Exercice updateExercise(Long id, ExerciceUpdateRequest updated) {
        Exercice existing = findExerciseById(id);
        StatutPublication avant = existing.getStatut();
        existing.setTitre(updated.titre());
        existing.setType(updated.type());
        existing.setNiveau(updated.niveau());
        if (updated.consigne() != null) {
            existing.setConsigne(updated.consigne());
        }
        if (updated.tags() != null) {
            existing.setTags(new ArrayList<>(updated.tags()));
        }
        if (updated.statut() != null) {
            existing.setStatut(updated.statut());
        }
        if (updated.sujet() != null) {
            existing.setSujet(resolveSubject(updated.sujet()));
        }
        if (updated.grille() != null) {
            existing.setGrille(resolveRubric(updated.grille()));
        }
        return enregistrer(existing, avant);
    }

    public Exercice changeExerciseStatus(Long id, StatutPublication statut) {
        Exercice existing = findExerciseById(id);
        StatutPublication avant = existing.getStatut();
        existing.setStatut(statut);
        return enregistrer(existing, avant);
    }

    public void deleteExercise(Long id) {
        Exercice existing = findExerciseById(id);
        exerciceRepository.delete(existing);
    }

    // --- Publication : les apprenants sont prévenus une seule fois, au passage à PUBLIE ---

    private Exercice enregistrer(Exercice exercice, StatutPublication avant) {
        Exercice saved = exerciceRepository.save(exercice);
        if (vientDEtrePublie(avant, saved.getStatut())) {
            contentProducer.publishExercisePublished(saved);
        }
        return saved;
    }

    private SujetOral enregistrer(SujetOral sujet, StatutPublication avant) {
        SujetOral saved = sujetRepository.save(sujet);
        // Sans certification, le sujet n'est proposé dans aucun examen : rien à annoncer
        if (vientDEtrePublie(avant, saved.getStatut()) && saved.getCertification() != null) {
            contentProducer.publishSubjectPublished(saved);
        }
        return saved;
    }

    private static boolean vientDEtrePublie(StatutPublication avant, StatutPublication apres) {
        return apres == StatutPublication.PUBLIE && avant != StatutPublication.PUBLIE;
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
