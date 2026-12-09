package com.oraltrainer.userservice.controller;

import com.oraltrainer.userservice.entity.CodeRole;
import com.oraltrainer.userservice.entity.Role;
import com.oraltrainer.userservice.entity.StatutCompte;
import com.oraltrainer.userservice.entity.Utilisateur;
import com.oraltrainer.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Utilisateurs", description = "CRUD des profils utilisateurs, activation/désactivation et rôles Keycloak")
public class UtilisateurController {

    private final UserService userService;

    public UtilisateurController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Lister tous les utilisateurs")
    public List<Utilisateur> findAll() {
        return userService.findAllUsers();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un utilisateur par ID")
    public Utilisateur findById(@PathVariable Long id) {
        return userService.findUserById(id);
    }

    @GetMapping("/by-keycloak/{keycloakId}")
    @Operation(summary = "Récupérer un utilisateur par son identifiant Keycloak")
    public Utilisateur findByKeycloakId(@PathVariable String keycloakId) {
        return userService.findByKeycloakId(keycloakId);
    }

    @PostMapping
    @Operation(summary = "Créer un utilisateur")
    public ResponseEntity<Utilisateur> create(@Valid @RequestBody Utilisateur utilisateur) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(utilisateur));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour un utilisateur")
    public Utilisateur update(@PathVariable Long id, @Valid @RequestBody Utilisateur utilisateur) {
        return userService.updateUser(id, utilisateur);
    }

    @PutMapping("/{id}/activate")
    @Operation(summary = "Activer un compte utilisateur")
    public Utilisateur activate(@PathVariable Long id) {
        return userService.changeStatus(id, StatutCompte.ACTIF);
    }

    @PutMapping("/{id}/deactivate")
    @Operation(summary = "Désactiver un compte utilisateur")
    public Utilisateur deactivate(@PathVariable Long id) {
        return userService.changeStatus(id, StatutCompte.INACTIF);
    }

    @GetMapping("/{id}/roles")
    @Operation(summary = "Consulter les rôles d'un utilisateur")
    public Set<Role> getRoles(@PathVariable Long id) {
        return userService.getUserRoles(id);
    }

    @PutMapping("/{id}/roles")
    @Operation(summary = "Mettre à jour les rôles d'un utilisateur (liste de CodeRole)")
    public Utilisateur updateRoles(@PathVariable Long id, @RequestBody List<CodeRole> roles) {
        return userService.updateUserRoles(id, roles);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un utilisateur")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
