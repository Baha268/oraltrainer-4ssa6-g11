package com.oraltrainer.userservice.config;

import com.oraltrainer.userservice.entity.CodeRole;
import com.oraltrainer.userservice.entity.Role;
import com.oraltrainer.userservice.entity.StatutCompte;
import com.oraltrainer.userservice.entity.Utilisateur;
import com.oraltrainer.userservice.repository.RoleRepository;
import com.oraltrainer.userservice.repository.UtilisateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Initialise les rôles Keycloak et quelques profils de test au démarrage.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UtilisateurRepository utilisateurRepository;

    public DataInitializer(RoleRepository roleRepository, UtilisateurRepository utilisateurRepository) {
        this.roleRepository = roleRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Override
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            return;
        }

        Role apprenant = saveRole(CodeRole.APPRENANT, "Apprenant préparant une certification orale");
        Role formateur = saveRole(CodeRole.FORMATEUR, "Formateur encadrant des classes et feedbacks");
        saveRole(CodeRole.ADMIN_ETABLISSEMENT, "Administrateur d'établissement partenaire");
        Role admin = saveRole(CodeRole.ADMIN, "Administrateur plateforme OralTrain");

        if (utilisateurRepository.count() == 0) {
            utilisateurRepository.save(buildUser("kc-apprenant-001", "Ben Ali", "Sarra", "sarra.benali@oraltrain.local", Set.of(apprenant)));
            utilisateurRepository.save(buildUser("kc-formateur-001", "Douss", "Rim", "rim.douss@oraltrain.local", Set.of(formateur)));
            utilisateurRepository.save(buildUser("kc-admin-001", "Cherif", "Beha Eddine", "beha.cherif@oraltrain.local", Set.of(admin, formateur)));
        }
    }

    private Role saveRole(CodeRole code, String libelle) {
        Role role = new Role();
        role.setCode(code);
        role.setLibelle(libelle);
        return roleRepository.save(role);
    }

    private Utilisateur buildUser(String kcId, String nom, String prenom, String email, Set<Role> roles) {
        Utilisateur u = new Utilisateur();
        u.setKeycloakId(kcId);
        u.setNom(nom);
        u.setPrenom(prenom);
        u.setEmail(email);
        u.setStatut(StatutCompte.ACTIF);
        u.setDateCreation(LocalDateTime.now());
        u.setRoles(roles);
        return u;
    }
}
