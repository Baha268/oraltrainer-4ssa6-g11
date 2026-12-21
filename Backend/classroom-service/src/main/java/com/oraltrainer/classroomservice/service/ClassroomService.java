package com.oraltrainer.classroomservice.service;

import com.oraltrainer.classroomservice.clientfeign.ContentClient;
import com.oraltrainer.classroomservice.clientfeign.ProgressClient;
import com.oraltrainer.classroomservice.clientfeign.UserClient;
import com.oraltrainer.classroomservice.dto.ClassDashboardDto;
import com.oraltrainer.classroomservice.dto.ProgressSummaryDto;
import com.oraltrainer.classroomservice.dto.UtilisateurDto;
import com.oraltrainer.classroomservice.entity.*;
import com.oraltrainer.classroomservice.exception.ResourceNotFoundException;
import com.oraltrainer.classroomservice.producer.ClassroomProducer;
import com.oraltrainer.classroomservice.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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
        return etablissementRepository.save(etablissement);
    }

    public Etablissement updateEstablishment(Long id, Etablissement updated) {
        Etablissement existing = findEstablishmentById(id);
        existing.setNom(updated.getNom());
        existing.setAdresse(updated.getAdresse());
        existing.setVille(updated.getVille());
        return etablissementRepository.save(existing);
    }

    public void deleteEstablishment(Long id) {
        Etablissement existing = findEstablishmentById(id);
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
        List<Long> learnerIds = classe.getInscriptions().stream()
                .filter(i -> i.getStatut() == StatutInscription.ACTIVE)
                .map(Inscription::getApprenantId)
                .distinct()
                .toList();

        UtilisateurDto formateur = classe.getFormateurId() != null
                ? userClient.getUserById(classe.getFormateurId())
                : null;
        List<UtilisateurDto> apprenants = learnerIds.stream()
                .map(userClient::getUserById)
                .toList();
        List<ProgressSummaryDto> progressions = learnerIds.isEmpty()
                ? List.of()
                : progressClient.getProgressSummary(learnerIds);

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
        return dto;
    }

    public Classe createClass(Classe classe) {
        if (classe.getEtablissement() != null && classe.getEtablissement().getId() != null) {
            classe.setEtablissement(findEstablishmentById(classe.getEtablissement().getId()));
        }
        classe.setInscriptions(classe.getInscriptions());
        classe.setParcours(classe.getParcours());
        classe.setCommentaires(classe.getCommentaires());
        return classeRepository.save(classe);
    }

    public Classe updateClass(Long id, Classe updated) {
        Classe existing = findClassById(id);
        existing.setNom(updated.getNom());
        existing.setNiveau(updated.getNiveau());
        existing.setAnneeScolaire(updated.getAnneeScolaire());
        existing.setFormateurId(updated.getFormateurId());
        if (updated.getStatut() != null) {
            existing.setStatut(updated.getStatut());
        }
        if (updated.getEtablissement() != null && updated.getEtablissement().getId() != null) {
            existing.setEtablissement(findEstablishmentById(updated.getEtablissement().getId()));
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
        if (path.getSubjectIds() != null) {
            for (Long subjectId : path.getSubjectIds()) {
                contentClient.getSubjectById(subjectId);
            }
        }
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
                classe.getFormateurId()
        );
        return saved;
    }

    public ParcoursAssigne updatePath(Long classeId, Long pathId, ParcoursAssigne updated) {
        Classe classe = findClassById(classeId);
        ParcoursAssigne existing = classe.getParcours().stream()
                .filter(p -> p.getId().equals(pathId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Parcours introuvable : id=" + pathId));
        existing.setCertificationId(updated.getCertificationId());
        existing.setSubjectIds(updated.getSubjectIds());
        existing.setDateLimite(updated.getDateLimite());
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

    public CommentaireFormateur updateComment(Long classeId, Long commentId, CommentaireFormateur updated) {
        Classe classe = findClassById(classeId);
        CommentaireFormateur existing = classe.getCommentaires().stream()
                .filter(c -> c.getId().equals(commentId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Commentaire introuvable : id=" + commentId));
        existing.setContenu(updated.getContenu());
        existing.setFeedbackId(updated.getFeedbackId());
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
}
