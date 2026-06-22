package com.softlend.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class OfferCreateRequest {

    @NotBlank(message = "lender is required")
    private String lender;

    @NotNull(message = "amount is required")
    @Positive(message = "amount must be positive")
    private BigDecimal amount;

    @NotNull(message = "interest_rate is required")
    private BigDecimal interestRate;

    @NotNull(message = "tenure_months is required")
    @Positive(message = "tenure_months must be positive")
    private Integer tenureMonths;

    // Optional - defaults to 650 if not supplied (matches schema default)
    private Integer minScoreRequired;

    public String getLender() { return lender; }
    public void setLender(String lender) { this.lender = lender; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getInterestRate() { return interestRate; }
    public void setInterestRate(BigDecimal interestRate) { this.interestRate = interestRate; }
    public Integer getTenureMonths() { return tenureMonths; }
    public void setTenureMonths(Integer tenureMonths) { this.tenureMonths = tenureMonths; }
    public Integer getMinScoreRequired() { return minScoreRequired; }
    public void setMinScoreRequired(Integer minScoreRequired) { this.minScoreRequired = minScoreRequired; }
}
