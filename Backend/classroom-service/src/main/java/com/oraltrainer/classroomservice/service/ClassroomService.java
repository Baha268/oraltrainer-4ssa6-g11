package com.oraltrainer.classroomservice.service;

import com.oraltrainer.classroomservice.dto.ClasseUpdateRequest;
import com.oraltrainer.classroomservice.dto.CommentaireUpdateRequest;
import com.oraltrainer.classroomservice.dto.EtablissementUpdateRequest;
import com.oraltrainer.classroomservice.dto.ParcoursUpdateRequest;
import com.oraltrainer.classroomservice.clientfeign.ContentClient;
import com.oraltrainer.classroomservice.clientfeign.ProgressClient;
import com.oraltrainer.classroomservice.clientfeign.UserClient;
import com.oraltrainer.classroomservice.dto.ClassDashboardDto;
import com.oraltrainer.classroomservice.dto.ProgressSummaryDto;
import com.oraltrainer.classroomservice.dto.UtilisateurDto;
import com.oraltrainer.classroomservice.entity.*;
import com.oraltrainer.classroomservice.exception.ResourceNotFoundException;
import com.oraltrainer.classroomservice.exception.ServiceIndisponibleException;
import com.oraltrainer.classroomservice.producer.ClassroomProducer;
import com.oraltrainer.classroomservice.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Service métier de gestion des établissements, classes, inscriptions, parcours assignés et commentaires.
 */
@Service
@Transactional
public class ClassroomService {

    private final EtablissementRepository etablissementRepository;
    private final ClasseRepository classeRepository;
    private final InscriptionRepository inscriptionRepository;
    private final ParcoursAssigneRepository parcoursRepository;
    private final CommentaireFormateurRepository commentaireRepository;
    private final ProgressClient progressClient;
    private final ContentClient contentClient;
    private final UserClient userClient;
    private final ClassroomProducer classroomProducer;

    public ClassroomService(
            EtablissementRepository etablissementRepository,
            ClasseRepository classeRepository,
            InscriptionRepository inscriptionRepository,
            ParcoursAssigneRepository parcoursRepository,
            CommentaireFormateurRepository commentaireRepository,
            ProgressClient progressClient,
            ContentClient contentClient,
            UserClient userClient,
            ClassroomProducer classroomProducer
    ) {
        this.etablissementRepository = etablissementRepository;
        this.classeRepository = classeRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.parcoursRepository = parcoursRepository;
        this.commentaireRepository = commentaireRepository;
        this.progressClient = progressClient;
        this.contentClient = contentClient;
        this.userClient = userClient;
        this.classroomProducer = classroomProducer;
    }

    // --- Établissements ---

    @Transactional(readOnly = true)
    public List<Etablissement> findAllEstablishments() {
        return etablissementRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Etablissement findEstablishmentById(Long id) {
        return etablissementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Établissement introuvable : id=" + id));
    }

    public Etablissement createEstablishment(Etablissement etablissement) {
        etablissement.setId(null);
        return etablissementRepository.save(etablissement);
    }

    public Etablissement updateEstablishment(Long id, EtablissementUpdateRequest updated) {
        Etablissement existing = findEstablishmentById(id);
        existing.setNom(updated.nom());
        if (updated.adresse() != null) {
            existing.setAdresse(updated.adresse());
        }
        if (updated.ville() != null) {
            existing.setVille(updated.ville());
        }
        return etablissementRepository.save(existing);
    }

    public void deleteEstablishment(Long id) {
        Etablissement existing = findEstablishmentById(id);
        // La suppression en cascade effacerait les classes, inscriptions et commentaires
        if (!classeRepository.findByEtablissementId(id).isEmpty()) {
            throw new IllegalStateException("Cet établissement contient encore des classes : supprimez-les ou déplacez-les d'abord");
        }
        etablissementRepository.delete(existing);
    }

    // --- Classes ---

    @Transactional(readOnly = true)
    public List<Classe> findClasses(Long establishmentId, Long formateurId) {
        if (establishmentId != null) {
            return classeRepository.findByEtablissementId(establishmentId);
        }
        if (formateurId != null) {
            return classeRepository.findByFormateurId(formateurId);
        }
        return classeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Classe findClassById(Long id) {
        return classeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Classe introuvable : id=" + id));
    }

    @Transactional(readOnly = true)
    public List<Classe> findClassesByLearner(Long userId) {
        return classeRepository.findDistinctByInscriptionsApprenantId(userId);
    }

    @Transactional(readOnly = true)
    public ClassDashboardDto getDashboard(Long id) {
        Classe classe = findClassById(id);
        List<Long> learnerIds = activeLearnerIds(classe);

        UtilisateurDto formateur = classe.getFormateurId() != null
                ? userClient.getUserById(classe.getFormateurId())
                : null;
        List<UtilisateurDto> apprenants = learnerIds.stream()
                .map(userClient::getUserById)
                .toList();
        List<ProgressSummaryDto> progressions = List.of();
        boolean resultatsIndisponibles = false;
        try {
            if (!learnerIds.isEmpty()) {
                progressions = progressClient.getProgressSummary(learnerIds);
            }
        } catch (ServiceIndisponibleException ex) {
            resultatsIndisponibles = true;
        }

        ClassDashboardDto dto = new ClassDashboardDto();
        dto.setClasseId(classe.getId());
        dto.setNom(classe.getNom());
        dto.setNiveau(classe.getNiveau() != null ? classe.getNiveau().name() : null);
        dto.setStatut(classe.getStatut() != null ? classe.getStatut().name() : null);
        dto.setFormateur(formateur);
        dto.setApprenants(apprenants);
        dto.setNbApprenantsActifs(learnerIds.size());
        dto.setNbParcoursAssignes(classe.getParcours().size());
        dto.setNbCommentairesFormateur(classe.getCommentaires().size());
        dto.setProgressions(progressions);
        OptionalDouble moyenne = progressions.stream().mapToDouble(ProgressSummaryDto::getMoyenneScores).average();
        dto.setMoyenneClasse(moyenne.isPresent() ? Math.round(moyenne.getAsDouble() * 10.0) / 10.0 : null);
        dto.setApprenantsEnDifficulte(progressions.stream()
                .filter(p -> "BAISSE".equals(p.getTendance()) || p.getNbAlertesOuvertes() > 0)
                .map(ProgressSummaryDto::getUserId)
                .toList());
        // Réponse partielle : au moins un service distant n'a pas répondu
        dto.setDonneesPartielles(resultatsIndisponibles
                || (formateur != null && formateur.isIndisponible())
                || apprenants.stream().anyMatch(UtilisateurDto::isIndisponible));
        return dto;
    }

    public Classe createClass(Classe classe) {
        // OpenFeign : 404 si le formateur n'existe pas, accepté si user-service est arrêté (fallback)
        userClient.getUserById(classe.getFormateurId());
        if (classe.getEtablissement() != null && classe.getEtablissement().getId() != null) {
            classe.setEtablissement(findEstablishmentById(classe.getEtablissement().getId()));
        }
        return classeRepository.save(classe);
    }

    public Classe updateClass(Long id, ClasseUpdateRequest updated) {
        Classe existing = findClassById(id);
        existing.setNom(updated.nom());
        existing.setNiveau(updated.niveau());
        if (!updated.formateurId().equals(existing.getFormateurId())) {
            userClient.getUserById(updated.formateurId());
        }
        existing.setFormateurId(updated.formateurId());
        if (updated.anneeScolaire() != null && !updated.anneeScolaire().isBlank()) {
            existing.setAnneeScolaire(updated.anneeScolaire());
        }
        if (updated.statut() != null) {
            existing.setStatut(updated.statut());
        }
        if (updated.etablissement() != null && updated.etablissement().getId() != null) {
            existing.setEtablissement(findEstablishmentById(updated.etablissement().getId()));
        }
        return classeRepository.save(existing);
    }

    public Classe closeClass(Long id) {
        Classe existing = findClassById(id);
        existing.setStatut(StatutClasse.FERMEE);
        return classeRepository.save(existing);
    }

    public void deleteClass(Long id) {
        Classe existing = findClassById(id);
        classeRepository.delete(existing);
    }

    // --- Inscriptions ---

    @Transactional(readOnly = true)
    public List<Inscription> findEnrollments(Long classeId) {
        return findClassById(classeId).getInscriptions();
    }

    public Inscription addEnrollment(Long classeId, Inscription inscription) {
        Classe classe = findClassById(classeId);
        if (inscriptionRepository.existsByClasseIdAndApprenantId(classeId, inscription.getApprenantId())) {
            throw new IllegalStateException("L'apprenant id=" + inscription.getApprenantId() + " est déjà inscrit dans cette classe");
        }
        if (classe.getStatut() != StatutClasse.OUVERTE) {
            throw new IllegalStateException("La classe n'est plus ouverte aux inscriptions (statut : " + classe.getStatut() + ")");
        }
        // Appel synchrone OpenFeign : un apprenant inconnu de user-service donne un 404
        userClient.getUserById(inscription.getApprenantId());
        if (inscription.getDateInscription() == null) {
            inscription.setDateInscription(LocalDate.now());
        }
        if (inscription.getStatut() == null) {
            inscription.setStatut(StatutInscription.ACTIVE);
        }
        classe.addInscription(inscription);
        return inscriptionRepository.save(inscription);
    }

    public void deleteEnrollment(Long classeId, Long enrollmentId) {
        Classe classe = findClassById(classeId);
        Inscription target = classe.getInscriptions().stream()
                .filter(i -> i.getId().equals(enrollmentId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Inscription introuvable : id=" + enrollmentId));
        classe.getInscriptions().remove(target);
        inscriptionRepository.delete(target);
    }

    // --- Parcours assignés ---

    @Transactional(readOnly = true)
    public List<ParcoursAssigne> findPaths(Long classeId) {
        return findClassById(classeId).getParcours();
    }

    public ParcoursAssigne addPath(Long classeId, ParcoursAssigne path) {
        Classe classe = findClassById(classeId);
        verifySubjects(path.getSubjectIds());
        if (path.getDateAffectation() == null) {
            path.setDateAffectation(LocalDate.now());
        }
        classe.addParcours(path);
        ParcoursAssigne saved = parcoursRepository.save(path);
        classroomProducer.publishPathAssigned(
                classeId,
                saved.getId(),
                saved.getCertificationId(),
                saved.getSubjectIds(),
                classe.getFormateurId(),
                activeLearnerIds(classe)
        );
        return saved;
    }

    public ParcoursAssigne updatePath(Long classeId, Long pathId, ParcoursUpdateRequest updated) {
        Classe classe = findClassById(classeId);
        ParcoursAssigne existing = classe.getParcours().stream()
                .filter(p -> p.getId().equals(pathId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Parcours introuvable : id=" + pathId));
        existing.setCertificationId(updated.certificationId());
        if (updated.subjectIds() != null) {
            verifySubjects(updated.subjectIds());
            existing.setSubjectIds(new ArrayList<>(updated.subjectIds()));
        }
        if (updated.dateLimite() != null) {
            existing.setDateLimite(updated.dateLimite());
        }
        return parcoursRepository.save(existing);
    }

    public void deletePath(Long classeId, Long pathId) {
        Classe classe = findClassById(classeId);
        ParcoursAssigne target = classe.getParcours().stream()
                .filter(p -> p.getId().equals(pathId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Parcours introuvable : id=" + pathId));
        classe.getParcours().remove(target);
        parcoursRepository.delete(target);
    }

    // --- Commentaires formateur ---

    @Transactional(readOnly = true)
    public List<CommentaireFormateur> findComments(Long classeId) {
        return findClassById(classeId).getCommentaires();
    }

    public CommentaireFormateur addComment(Long classeId, CommentaireFormateur comment) {
        Classe classe = findClassById(classeId);
        if (comment.getDateCreation() == null) {
            comment.setDateCreation(LocalDateTime.now());
        }
        classe.addCommentaire(comment);
        CommentaireFormateur saved = commentaireRepository.save(comment);
        classroomProducer.publishTrainerCommentAdded(
                classeId,
                saved.getId(),
                saved.getApprenantId(),
                saved.getFormateurId(),
                saved.getContenu()
        );
        return saved;
    }

    public CommentaireFormateur updateComment(Long classeId, Long commentId, CommentaireUpdateRequest updated) {
        Classe classe = findClassById(classeId);
        CommentaireFormateur existing = classe.getCommentaires().stream()
                .filter(c -> c.getId().equals(commentId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Commentaire introuvable : id=" + commentId));
        existing.setContenu(updated.contenu());
        if (updated.feedbackId() != null) {
            existing.setFeedbackId(updated.feedbackId());
        }
        return commentaireRepository.save(existing);
    }

    public void deleteComment(Long classeId, Long commentId) {
        Classe classe = findClassById(classeId);
        CommentaireFormateur target = classe.getCommentaires().stream()
                .filter(c -> c.getId().equals(commentId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Commentaire introuvable : id=" + commentId));
        classe.getCommentaires().remove(target);
        commentaireRepository.delete(target);
    }

    private List<Long> activeLearnerIds(Classe classe) {
        return classe.getInscriptions().stream()
                .filter(i -> i.getStatut() == StatutInscription.ACTIVE)
                .map(Inscription::getApprenantId)
                .distinct()
                .toList();
    }

    private void verifySubjects(List<Long> subjectIds) {
        if (subjectIds != null) {
            subjectIds.forEach(contentClient::getSubjectById);
        }
    }
}
