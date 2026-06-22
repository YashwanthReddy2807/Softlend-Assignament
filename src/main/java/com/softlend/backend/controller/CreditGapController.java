package com.softlend.backend.controller;

import com.softlend.backend.dto.CreditGapCreateRequest;
import com.softlend.backend.dto.CreditGapResolveResponse;
import com.softlend.backend.dto.CreditGapResponse;
import com.softlend.backend.service.CreditGapService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class CreditGapController {

    private final CreditGapService creditGapService;

    public CreditGapController(CreditGapService creditGapService) {
        this.creditGapService = creditGapService;
    }

    @PostMapping("/customers/{id}/credit-gaps")
    public ResponseEntity<CreditGapResponse> createGap(@PathVariable Long id,
                                                         @Valid @RequestBody CreditGapCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(creditGapService.createGap(id, request));
    }

    @PatchMapping("/credit-gaps/{id}/resolve")
    public ResponseEntity<CreditGapResolveResponse> resolveGap(@PathVariable Long id) {
        return ResponseEntity.ok(creditGapService.resolveGap(id));
    }
}
