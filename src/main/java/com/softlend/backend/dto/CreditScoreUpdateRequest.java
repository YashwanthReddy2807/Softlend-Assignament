package com.softlend.backend.dto;

import jakarta.validation.constraints.NotNull;

public class CreditScoreUpdateRequest {

    @NotNull(message = "cibil_score is required")
    private Integer cibilScore;

    public Integer getCibilScore() {
        return cibilScore;
    }

    public void setCibilScore(Integer cibilScore) {
        this.cibilScore = cibilScore;
    }
}
