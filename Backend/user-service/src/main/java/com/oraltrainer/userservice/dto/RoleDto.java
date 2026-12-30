package com.oraltrainer.userservice.dto;

import com.oraltrainer.userservice.entity.CodeRole;

/**
 * DTO représentant un rôle applicatif.
 */
public class RoleDto {

    private Long id;
    private CodeRole code;
    private String libelle;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CodeRole getCode() { return code; }
    public void setCode(CodeRole code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
}
