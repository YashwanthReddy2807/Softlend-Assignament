package com.softlend.backend.service;

import com.softlend.backend.dto.*;
import com.softlend.backend.entity.Customer;
import com.softlend.backend.entity.GapStatus;
import com.softlend.backend.exception.ApiException;
import com.softlend.backend.repository.CreditGapRepository;
import com.softlend.backend.repository.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class CustomerService {

    private static final Pattern PAN_PATTERN = Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]{1}$");
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^[0-9]{10}$");

    private final CustomerRepository customerRepository;
    private final CreditGapRepository creditGapRepository;

    public CustomerService(CustomerRepository customerRepository, CreditGapRepository creditGapRepository) {
        this.customerRepository = customerRepository;
        this.creditGapRepository = creditGapRepository;
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerCreateRequest request) {
        String mobile = request.getMobile() == null ? "" : request.getMobile().trim();
        String pan = request.getPan() == null ? "" : request.getPan().trim().toUpperCase();

        if (!MOBILE_PATTERN.matcher(mobile).matches()) {
            throw ApiException.badRequest("INVALID_MOBILE", "Mobile must be exactly 10 digits");
        }
        if (!PAN_PATTERN.matcher(pan).matches()) {
            throw ApiException.badRequest("INVALID_PAN", "PAN must match the format ABCDE1234F");
        }
        if (customerRepository.existsByMobile(mobile)) {
            throw ApiException.conflict("MOBILE_ALREADY_EXISTS", "A customer with this mobile number already exists");
        }

        Customer customer = new Customer(request.getName().trim(), mobile, pan);
        customer = customerRepository.save(customer);
        return new CustomerResponse(customer.getId(), customer.getName(), customer.getMobile());
    }

    @Transactional
    public CreditScoreResponse updateCreditScore(Long customerId, CreditScoreUpdateRequest request) {
        Customer customer = getCustomerOrThrow(customerId);

        int score = request.getCibilScore();
        if (score < 300 || score > 900) {
            throw ApiException.badRequest("INVALID_SCORE", "cibil_score must be between 300 and 900");
        }

        customer.setCibilScore(score);
        customer.setScoreFetchedAt(LocalDateTime.now());
        customerRepository.save(customer);

        return new CreditScoreResponse(customer.getId(), customer.getCibilScore(), customer.getScoreFetchedAt());
    }

    @Transactional(readOnly = true)
    public CreditProfileResponse getCreditProfile(Long customerId) {
        Customer customer = getCustomerOrThrow(customerId);
        List<com.softlend.backend.entity.CreditGap> gaps =
                creditGapRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);

        long openGaps = gaps.stream().filter(g -> g.getStatus() == GapStatus.OPEN).count();
        long resolvedGaps = gaps.stream().filter(g -> g.getStatus() == GapStatus.RESOLVED).count();

        int openGain = gaps.stream()
                .filter(g -> g.getStatus() == GapStatus.OPEN)
                .mapToInt(com.softlend.backend.entity.CreditGap::getEstimatedScoreGain)
                .sum();

        Integer potentialScore = customer.getCibilScore() == null ? null : customer.getCibilScore() + openGain;

        List<CreditGapDetail> gapDetails = gaps.stream()
                .map(g -> new CreditGapDetail(g.getId(), g.getFactor(), g.getImpact().getValue(),
                        g.getEstimatedScoreGain(), g.getActionDescription(), g.getStatus().getValue()))
                .toList();

        return new CreditProfileResponse(customer.getId(), customer.getName(), customer.getCibilScore(),
                customer.getScoreFetchedAt(), potentialScore, gapDetails, openGaps, resolvedGaps);
    }

    @Transactional(readOnly = true)
    public ImprovementSummaryResponse getImprovementSummary(Long customerId) {
        getCustomerOrThrow(customerId);
        List<com.softlend.backend.entity.CreditGap> gaps =
                creditGapRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);

        long resolvedCount = gaps.stream().filter(g -> g.getStatus() == GapStatus.RESOLVED).count();
        int recovered = gaps.stream()
                .filter(g -> g.getStatus() == GapStatus.RESOLVED)
                .mapToInt(com.softlend.backend.entity.CreditGap::getEstimatedScoreGain)
                .sum();
        int remaining = gaps.stream()
                .filter(g -> g.getStatus() == GapStatus.OPEN)
                .mapToInt(com.softlend.backend.entity.CreditGap::getEstimatedScoreGain)
                .sum();

        return new ImprovementSummaryResponse(customerId, resolvedCount, recovered, remaining);
    }

    /** Package-visible so CreditGapService / OfferService can reuse the same lookup + 404 contract. */
    Customer getCustomerOrThrow(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND",
                        "Customer with id " + customerId + " was not found"));
    }

    public Customer findById(Long customerId) {
        return getCustomerOrThrow(customerId);
    }
}
