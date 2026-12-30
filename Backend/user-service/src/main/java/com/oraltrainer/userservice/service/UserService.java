package com.oraltrainer.userservice.service;

import com.oraltrainer.userservice.dto.KeycloakIdentity;
import com.oraltrainer.userservice.dto.UtilisateurUpdateRequest;
import com.oraltrainer.userservice.entity.CodeRole;
import com.oraltrainer.userservice.entity.Role;
import com.oraltrainer.userservice.entity.StatutCompte;
import com.oraltrainer.userservice.entity.Utilisateur;
import com.oraltrainer.userservice.exception.ResourceNotFoundException;
import com.oraltrainer.userservice.producer.UserProducer;
import com.oraltrainer.userservice.repository.RoleRepository;
import com.oraltrainer.userservice.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service métier de gestion des utilisateurs et des rôles applicatifs.
 */
@Service
@Transactional
public class UserService {

    private final UtilisateurRepository utilisateurRepository;
    private final RoleRepository roleRepository;
    private final UserProducer userProducer;

    public UserService(UtilisateurRepository utilisateurRepository, RoleRepository roleRepository, UserProducer userProducer) {
        this.utilisateurRepository = utilisateurRepository;
        this.roleRepository = roleRepository;
        this.userProducer = userProducer;
    }

    @Transactional(readOnly = true)
    public List<Utilisateur> findAllUsers() {
        return utilisateurRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Utilisateur findUserById(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : id=" + id));
    }

    @Transactional(readOnly = true)
    public Utilisateur findByKeycloakId(String keycloakId) {
        return utilisateurRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : keycloakId=" + keycloakId));
    }

    public Utilisateur createUser(Utilisateur user) {
        if (utilisateurRepository.existsByKeycloakId(user.getKeycloakId())) {
            throw new IllegalStateException("Un utilisateur avec keycloakId '" + user.getKeycloakId() + "' existe déjà");
        }
        if (utilisateurRepository.existsByEmail(user.getEmail())) {
            throw new IllegalStateException("Un utilisateur avec l'email '" + user.getEmail() + "' existe déjà");
        }
        user.setId(null);
        user.setRoles(resolveRoles(user.getRoles()));
        if (user.getStatut() == null) {
            user.setStatut(StatutCompte.ACTIF);
        }
        if (user.getDateCreation() == null) {
            user.setDateCreation(LocalDateTime.now());
        }
        Utilisateur saved = utilisateurRepository.save(user);
        userProducer.publishUserRegistered(saved.getId(), saved.getEmail(), saved.getNom(), saved.getPrenom());
        return saved;
    }

    public Utilisateur updateUser(Long id, UtilisateurUpdateRequest updated) {
        Utilisateur existing = findUserById(id);
        if (updated.keycloakId() != null && !updated.keycloakId().isBlank()) {
            utilisateurRepository.findByKeycloakId(updated.keycloakId())
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw new IllegalStateException("keycloakId déjà utilisé : " + updated.keycloakId());
                    });
            existing.setKeycloakId(updated.keycloakId());
        }
        utilisateurRepository.findByEmail(updated.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalStateException("Email déjà utilisé : " + updated.email());
                });

        existing.setNom(updated.nom());
        existing.setPrenom(updated.prenom());
        existing.setEmail(updated.email());
        if (updated.statut() != null) {
            existing.setStatut(updated.statut());
        }
        if (updated.roles() != null && !updated.roles().isEmpty()) {
            existing.setRoles(resolveRoles(updated.roles()));
        }
        return utilisateurRepository.save(existing);
    }

    /**
     * Profil métier de l'utilisateur connecté. Au premier passage, le compte Keycloak est relié
     * au profil qui porte le même e-mail vérifié, sinon un profil est créé (événement user.registered).
     */
    public Utilisateur synchronizeCurrentUser(KeycloakIdentity identity) {
        return utilisateurRepository.findByKeycloakId(identity.subject())
                .orElseGet(() -> linkOrCreate(identity));
    }

    private Utilisateur linkOrCreate(KeycloakIdentity identity) {
        if (identity.email() == null || identity.email().isBlank()) {
            throw new IllegalArgumentException("Ce compte Keycloak n'a pas d'adresse e-mail : aucun profil OralTrain ne peut lui être associé");
        }
        Optional<Utilisateur> sameEmail = utilisateurRepository.findByEmail(identity.email());
        if (sameEmail.isPresent()) {
            if (!identity.emailVerified()) {
                throw new IllegalStateException("L'adresse e-mail doit être vérifiée dans Keycloak avant de relier ce compte");
            }
            Utilisateur existing = sameEmail.get();
            existing.setKeycloakId(identity.subject());
            return utilisateurRepository.save(existing);
        }
        Utilisateur profile = new Utilisateur();
        profile.setKeycloakId(identity.subject());
        profile.setNom(identity.lastName());
        profile.setPrenom(identity.firstName());
        profile.setEmail(identity.email());
        CodeRole code = identity.admin() ? CodeRole.ADMIN : CodeRole.APPRENANT;
        roleRepository.findByCode(code).ifPresent(role -> profile.setRoles(new HashSet<>(Set.of(role))));
        return createUser(profile);
    }

    public Utilisateur changeStatus(Long id, StatutCompte statut) {
        Utilisateur existing = findUserById(id);
        existing.setStatut(statut);
        return utilisateurRepository.save(existing);
    }

    @Transactional(readOnly = true)
    public Set<Role> getUserRoles(Long id) {
        return findUserById(id).getRoles();
    }

    public Utilisateur updateUserRoles(Long id, List<CodeRole> roleCodes) {
        Utilisateur existing = findUserById(id);
        if (roleCodes == null || roleCodes.isEmpty()) {
            throw new IllegalArgumentException("Au moins un rôle doit être fourni");
        }
        Set<Role> resolved = roleCodes.stream()
                .map(code -> roleRepository.findByCode(code)
                        .orElseThrow(() -> new ResourceNotFoundException("Rôle introuvable : " + code)))
                .collect(Collectors.toSet());
        existing.setRoles(resolved);
        return utilisateurRepository.save(existing);
    }

    public void deleteUser(Long id) {
        Utilisateur existing = findUserById(id);
        utilisateurRepository.delete(existing);
    }

    // --- Rôles ---

    @Transactional(readOnly = true)
    public List<Role> findAllRoles() {
        return roleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Role findRoleById(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rôle introuvable : id=" + id));
    }

    public Role createRole(Role role) {
        if (roleRepository.existsByCode(role.getCode())) {
            throw new IllegalStateException("Le rôle " + role.getCode() + " existe déjà");
        }
        role.setId(null);
        return roleRepository.save(role);
    }

    public Role updateRole(Long id, Role updated) {
        Role existing = findRoleById(id);
        roleRepository.findByCode(updated.getCode())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new IllegalStateException("Code rôle déjà utilisé : " + updated.getCode());
                });
        existing.setCode(updated.getCode());
        if (updated.getLibelle() != null) {
            existing.setLibelle(updated.getLibelle());
        }
        return roleRepository.save(existing);
    }

    public void deleteRole(Long id) {
        Role existing = findRoleById(id);
        roleRepository.delete(existing);
    }

    private Set<Role> resolveRoles(Set<Role> input) {
        if (input == null || input.isEmpty()) {
            Role defaultRole = roleRepository.findByCode(CodeRole.APPRENANT)
                    .orElseThrow(() -> new ResourceNotFoundException("Rôle par défaut APPRENANT introuvable"));
            return new HashSet<>(Set.of(defaultRole));
        }
        Set<Role> resolved = new HashSet<>();
        for (Role r : input) {
            if (r.getId() != null) {
                resolved.add(findRoleById(r.getId()));
            } else if (r.getCode() != null) {
                resolved.add(roleRepository.findByCode(r.getCode())
                        .orElseThrow(() -> new ResourceNotFoundException("Rôle introuvable : " + r.getCode())));
            }
        }
        return resolved;
    }
}
