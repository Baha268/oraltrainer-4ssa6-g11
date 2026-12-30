package com.oraltrainer.userservice.dto;

import com.oraltrainer.userservice.entity.Role;
import com.oraltrainer.userservice.entity.StatutCompte;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;

/**
 * Modification d'un profil utilisateur.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record UtilisateurUpdateRequest(
        String keycloakId,
        @NotBlank String nom,
        @NotBlank String prenom,
        @NotBlank @Email String email,
        StatutCompte statut,
        Set<Role> roles
) {}
