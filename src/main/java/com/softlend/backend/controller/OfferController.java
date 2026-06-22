package com.softlend.backend.controller;

import com.softlend.backend.dto.EmiResponse;
import com.softlend.backend.dto.OfferCreateRequest;
import com.softlend.backend.dto.OfferResponse;
import com.softlend.backend.dto.OfferStatusUpdateRequest;
import com.softlend.backend.service.OfferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @PostMapping("/customers/{id}/offers")
    public ResponseEntity<OfferResponse> createOffer(@PathVariable Long id,
                                                       @Valid @RequestBody OfferCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.createOffer(id, request));
    }

    @GetMapping("/customers/{id}/offers")
    public ResponseEntity<List<OfferResponse>> listOffers(@PathVariable Long id,
                                                            @RequestParam(required = false) Boolean locked) {
        return ResponseEntity.ok(offerService.listOffers(id, locked));
    }

    @PatchMapping("/offers/{id}/status")
    public ResponseEntity<OfferResponse> updateStatus(@PathVariable Long id,
                                                        @Valid @RequestBody OfferStatusUpdateRequest request) {
        return ResponseEntity.ok(offerService.updateStatus(id, request));
    }

    @GetMapping("/offers/{id}/emi")
    public ResponseEntity<EmiResponse> getEmi(@PathVariable Long id) {
        return ResponseEntity.ok(offerService.calculateEmi(id));
    }
}
