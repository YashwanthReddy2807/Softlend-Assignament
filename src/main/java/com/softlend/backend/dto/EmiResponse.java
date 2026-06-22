package com.softlend.backend.dto;

import java.math.BigDecimal;

public record EmiResponse(Long offerId, BigDecimal principal, BigDecimal interestRate,
                           Integer tenureMonths, BigDecimal monthlyEmi) {
}
