package com.oraltrainer.userservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

/**
 * Rôle applicatif attribuable aux utilisateurs.
 */
@Entity
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(unique = true, nullable = false)
    private CodeRole code;

    private String libelle;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CodeRole getCode() { return code; }
    public void setCode(CodeRole code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
}
