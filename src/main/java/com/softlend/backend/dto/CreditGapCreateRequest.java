package com.softlend.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CreditGapCreateRequest {

    @NotBlank(message = "factor is required")
    private String factor;

    @NotBlank(message = "current_value is required")
    private String currentValue;

    @NotBlank(message = "ideal_value is required")
    private String idealValue;

    @NotBlank(message = "impact is required")
    private String impact;

    @NotNull(message = "estimated_score_gain is required")
    @Positive(message = "estimated_score_gain must be a positive number")
    private Integer estimatedScoreGain;

    @NotBlank(message = "action_description is required")
    private String actionDescription;

    public String getFactor() { return factor; }
    public void setFactor(String factor) { this.factor = factor; }
    public String getCurrentValue() { return currentValue; }
    public void setCurrentValue(String currentValue) { this.currentValue = currentValue; }
    public String getIdealValue() { return idealValue; }
    public void setIdealValue(String idealValue) { this.idealValue = idealValue; }
    public String getImpact() { return impact; }
    public void setImpact(String impact) { this.impact = impact; }
    public Integer getEstimatedScoreGain() { return estimatedScoreGain; }
    public void setEstimatedScoreGain(Integer estimatedScoreGain) { this.estimatedScoreGain = estimatedScoreGain; }
    public String getActionDescription() { return actionDescription; }
    public void setActionDescription(String actionDescription) { this.actionDescription = actionDescription; }
}
