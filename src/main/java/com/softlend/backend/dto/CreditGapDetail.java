package com.softlend.backend.dto;

public record CreditGapDetail(Long id, String factor, String impact, Integer estimatedScoreGain,
                               String actionDescription, String status) {
}
