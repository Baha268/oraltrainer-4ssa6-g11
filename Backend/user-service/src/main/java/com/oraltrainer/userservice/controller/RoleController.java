package com.oraltrainer.userservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.oraltrainer.userservice.config.RestResponses;
import com.oraltrainer.userservice.entity.Role;
import com.oraltrainer.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@Tag(name = "Rôles", description = "CRUD des rôles applicatifs (APPRENANT, FORMATEUR, ADMIN_ETABLISSEMENT, ADMIN)")
public class RoleController {

    private final UserService userService;

    public RoleController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Lister tous les rôles")
    public List<Role> findAll() {
        return userService.findAllRoles();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un rôle par ID")
    public Role findById(@PathVariable Long id) {
        return userService.findRoleById(id);
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @Operation(summary = "Créer un rôle")
    public ResponseEntity<Role> create(@Valid @RequestBody Role role) {
        Role created = userService.createRole(role);
        return RestResponses.created(created, created.getId());
    }

    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un rôle")
    public Role update(@PathVariable Long id, @Valid @RequestBody Role role) {
        return userService.updateRole(id, role);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un rôle")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.deleteRole(id);
        return ResponseEntity.noContent().build();
    }
}
