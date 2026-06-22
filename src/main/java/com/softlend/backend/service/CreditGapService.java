package com.softlend.backend.service;

import com.softlend.backend.dto.CreditGapCreateRequest;
import com.softlend.backend.dto.CreditGapResolveResponse;
import com.softlend.backend.dto.CreditGapResponse;
import com.softlend.backend.entity.CreditGap;
import com.softlend.backend.entity.GapStatus;
import com.softlend.backend.entity.ImpactLevel;
import com.softlend.backend.exception.ApiException;
import com.softlend.backend.repository.CreditGapRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class CreditGapService {

    private final CreditGapRepository creditGapRepository;
    private final CustomerService customerService;

    public CreditGapService(CreditGapRepository creditGapRepository, CustomerService customerService) {
        this.creditGapRepository = creditGapRepository;
        this.customerService = customerService;
    }

    @Transactional
    public CreditGapResponse createGap(Long customerId, CreditGapCreateRequest request) {
        // Ensures 404 CUSTOMER_NOT_FOUND if the parent customer doesn't exist.
        customerService.getCustomerOrThrow(customerId);

        ImpactLevel impact;
        try {
            impact = ImpactLevel.fromValue(request.getImpact());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("INVALID_IMPACT", ex.getMessage());
        }

        CreditGap gap = new CreditGap();
        gap.setCustomerId(customerId);
        gap.setFactor(request.getFactor());
        gap.setCurrentValue(request.getCurrentValue());
        gap.setIdealValue(request.getIdealValue());
        gap.setImpact(impact);
        gap.setEstimatedScoreGain(request.getEstimatedScoreGain());
        gap.setActionDescription(request.getActionDescription());
        gap.setStatus(GapStatus.OPEN);

        gap = creditGapRepository.save(gap);
        return new CreditGapResponse(gap.getId(), gap.getFactor(), gap.getStatus().getValue());
    }

    @Transactional
    public CreditGapResolveResponse resolveGap(Long gapId) {
        CreditGap gap = creditGapRepository.findById(gapId)
                .orElseThrow(() -> ApiException.notFound("GAP_NOT_FOUND",
                        "Credit gap with id " + gapId + " was not found"));

        gap.setStatus(GapStatus.RESOLVED);
        gap.setResolvedAt(LocalDateTime.now());
        gap = creditGapRepository.save(gap);

        return new CreditGapResolveResponse(gap.getId(), gap.getFactor(), gap.getStatus().getValue(),
                gap.getResolvedAt());
    }
}
