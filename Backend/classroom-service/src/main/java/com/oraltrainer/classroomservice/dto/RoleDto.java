package com.oraltrainer.classroomservice.dto;

/**
 * DTO représentant un rôle utilisateur récupéré depuis user-service.
 */
public class RoleDto {

    private Long id;
    private String code;
    private String libelle;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
}
