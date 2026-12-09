package com.oraltrainer.feedbackservice.dto;

/**
 * DTO représentant un critère d'évaluation récupéré depuis content-service.
 */
public class CritereEvaluationDto {

    private Long id;
    private String code;
    private String description;
    private double ponderation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getPonderation() { return ponderation; }
    public void setPonderation(double ponderation) { this.ponderation = ponderation; }
}
