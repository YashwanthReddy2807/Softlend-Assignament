package com.softlend.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CreditProfileResponse(Long customerId, String name, Integer cibilScore,
                                     LocalDateTime scoreFetchedAt, Integer potentialScore,
                                     List<CreditGapDetail> gaps, long openGaps, long resolvedGaps) {
}
