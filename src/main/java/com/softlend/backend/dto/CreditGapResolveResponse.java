package com.softlend.backend.dto;

import java.time.LocalDateTime;

public record CreditGapResolveResponse(Long id, String factor, String status, LocalDateTime resolvedAt) {
}
