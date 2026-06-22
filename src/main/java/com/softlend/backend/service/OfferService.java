package com.softlend.backend.service;

import com.softlend.backend.dto.EmiResponse;
import com.softlend.backend.dto.OfferCreateRequest;
import com.softlend.backend.dto.OfferResponse;
import com.softlend.backend.dto.OfferStatusUpdateRequest;
import com.softlend.backend.entity.Customer;
import com.softlend.backend.entity.Offer;
import com.softlend.backend.entity.OfferStatus;
import com.softlend.backend.exception.ApiException;
import com.softlend.backend.repository.OfferRepository;
import com.softlend.backend.util.EmiCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OfferService {

    private static final int DEFAULT_MIN_SCORE = 650;

    private final OfferRepository offerRepository;
    private final CustomerService customerService;

    public OfferService(OfferRepository offerRepository, CustomerService customerService) {
        this.offerRepository = offerRepository;
        this.customerService = customerService;
    }

    @Transactional
    public OfferResponse createOffer(Long customerId, OfferCreateRequest request) {
        Customer customer = customerService.getCustomerOrThrow(customerId);

        Offer offer = new Offer();
        offer.setCustomerId(customerId);
        offer.setLender(request.getLender());
        offer.setAmount(request.getAmount());
        offer.setInterestRate(request.getInterestRate());
        offer.setTenureMonths(request.getTenureMonths());
        offer.setMinScoreRequired(request.getMinScoreRequired() != null
                ? request.getMinScoreRequired() : DEFAULT_MIN_SCORE);
        offer.setStatus(OfferStatus.PENDING);

        offer = offerRepository.save(offer);
        return toResponse(offer, customer);
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> listOffers(Long customerId, Boolean lockedFilter) {
        Customer customer = customerService.getCustomerOrThrow(customerId);
        List<Offer> offers = offerRepository.findByCustomerId(customerId);

        return offers.stream()
                .map(o -> toResponse(o, customer))
                .filter(o -> lockedFilter == null || o.locked() == lockedFilter)
                .toList();
    }

    @Transactional
    public OfferResponse updateStatus(Long offerId, OfferStatusUpdateRequest request) {
        Offer offer = getOfferOrThrow(offerId);
        Customer customer = customerService.findById(offer.getCustomerId());

        OfferStatus requested;
        try {
            requested = OfferStatus.fromValue(request.getStatus());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("INVALID_STATUS", ex.getMessage());
        }

        if (!offer.getStatus().canTransitionTo(requested)) {
            throw ApiException.unprocessable("INVALID_TRANSITION",
                    "Cannot transition offer from '" + offer.getStatus().getValue()
                            + "' to '" + requested.getValue() + "'");
        }

        if (requested == OfferStatus.ACTIVE && isLocked(offer, customer)) {
            int score = customer.getCibilScore() == null ? 0 : customer.getCibilScore();
            throw ApiException.unprocessable("OFFER_LOCKED",
                    "Offer is locked. Customer score " + score + " is below required "
                            + offer.getMinScoreRequired() + ".");
        }

        offer.setStatus(requested);
        offer = offerRepository.save(offer);
        return toResponse(offer, customer);
    }

    @Transactional(readOnly = true)
    public EmiResponse calculateEmi(Long offerId) {
        Offer offer = getOfferOrThrow(offerId);
        var emi = EmiCalculator.calculate(offer.getAmount(), offer.getInterestRate(), offer.getTenureMonths());
        return new EmiResponse(offer.getId(), offer.getAmount(), offer.getInterestRate(),
                offer.getTenureMonths(), emi);
    }

    // --- helpers ---

    private boolean isLocked(Offer offer, Customer customer) {
        Integer score = customer.getCibilScore();
        if (score == null) {
            return true; // no score on file yet => treated as locked
        }
        return score < offer.getMinScoreRequired();
    }

    private OfferResponse toResponse(Offer offer, Customer customer) {
        boolean locked = isLocked(offer, customer);
        int score = customer.getCibilScore() == null ? 0 : customer.getCibilScore();
        int scoreGap = locked ? Math.max(offer.getMinScoreRequired() - score, 0) : 0;

        return new OfferResponse(offer.getId(), offer.getLender(), offer.getAmount(),
                offer.getInterestRate(), offer.getTenureMonths(), offer.getMinScoreRequired(),
                offer.getStatus().getValue(), locked, scoreGap);
    }

    private Offer getOfferOrThrow(Long offerId) {
        return offerRepository.findById(offerId)
                .orElseThrow(() -> ApiException.notFound("OFFER_NOT_FOUND",
                        "Offer with id " + offerId + " was not found"));
    }
}
