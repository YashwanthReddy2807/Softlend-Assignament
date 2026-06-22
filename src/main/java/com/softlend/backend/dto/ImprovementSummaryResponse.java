package com.softlend.backend.dto;

public record ImprovementSummaryResponse(Long customerId, long resolvedGaps,
                                          int totalScorePointsRecovered, int remainingPotentialGain) {
}
