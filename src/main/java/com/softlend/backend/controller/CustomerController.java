package com.softlend.backend.controller;

import com.softlend.backend.dto.*;
import com.softlend.backend.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> createCustomer(@Valid @RequestBody CustomerCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.createCustomer(request));
    }

    @PostMapping("/{id}/credit-score")
    public ResponseEntity<CreditScoreResponse> updateCreditScore(@PathVariable Long id,
                                                                   @Valid @RequestBody CreditScoreUpdateRequest request) {
        return ResponseEntity.ok(customerService.updateCreditScore(id, request));
    }

    @GetMapping("/{id}/credit-profile")
    public ResponseEntity<CreditProfileResponse> getCreditProfile(@PathVariable Long id) {
        return ResponseEntity.ok(customerService.getCreditProfile(id));
    }

    @GetMapping("/{id}/improvement-summary")
    public ResponseEntity<ImprovementSummaryResponse> getImprovementSummary(@PathVariable Long id) {
        return ResponseEntity.ok(customerService.getImprovementSummary(id));
    }
}
