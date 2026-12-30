package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.CodeCritere;

/**
 * DTO représentant un critère d'évaluation pondéré.
 */
public class CritereEvaluationDto {

    private Long id;
    private CodeCritere code;
    private String description;
    private double ponderation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CodeCritere getCode() { return code; }
    public void setCode(CodeCritere code) { this.code = code; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getPonderation() { return ponderation; }
    public void setPonderation(double ponderation) { this.ponderation = ponderation; }
}
