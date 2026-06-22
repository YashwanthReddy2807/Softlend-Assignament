package com.softlend.backend.dto;

import java.time.LocalDateTime;

public record CreditScoreResponse(Long customerId, Integer cibilScore, LocalDateTime scoreFetchedAt) {
}
