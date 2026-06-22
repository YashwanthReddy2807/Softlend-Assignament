package com.softlend.backend.dto;

import java.math.BigDecimal;

public record OfferResponse(Long id, String lender, BigDecimal amount, BigDecimal interestRate,
                             Integer tenureMonths, Integer minScoreRequired, String status,
                             boolean locked, int scoreGap) {
}
