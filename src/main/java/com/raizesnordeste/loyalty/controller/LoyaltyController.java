package com.raizesnordeste.loyalty.controller;

import com.raizesnordeste.loyalty.dto.ConsentUpdateRequest;
import com.raizesnordeste.loyalty.dto.EnrollLoyaltyRequest;
import com.raizesnordeste.loyalty.dto.LoyaltyAccountResponse;
import com.raizesnordeste.loyalty.dto.PointsAdjustmentRequest;
import com.raizesnordeste.loyalty.service.LoyaltyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/loyalty")
public class LoyaltyController {

    private final LoyaltyService loyaltyService;

    public LoyaltyController(LoyaltyService loyaltyService) {
        this.loyaltyService = loyaltyService;
    }

    public record DeleteResponse(String message) {}

    @PostMapping("/enroll")
    public ResponseEntity<LoyaltyAccountResponse> enroll(@Valid @RequestBody EnrollLoyaltyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(loyaltyService.enroll(request));
    }

    @GetMapping
    public ResponseEntity<List<LoyaltyAccountResponse>> findAll() {
        return ResponseEntity.ok(loyaltyService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoyaltyAccountResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(loyaltyService.findById(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<LoyaltyAccountResponse> findByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(loyaltyService.findByUserId(userId));
    }

    @PatchMapping("/{id}/points")
    public ResponseEntity<LoyaltyAccountResponse> adjustPoints(
            @PathVariable Long id,
            @Valid @RequestBody PointsAdjustmentRequest request
    ) {
        return ResponseEntity.ok(loyaltyService.adjustPoints(id, request));
    }

    @PatchMapping("/{id}/consent")
    public ResponseEntity<LoyaltyAccountResponse> updateConsent(
            @PathVariable Long id,
            @Valid @RequestBody ConsentUpdateRequest request
    ) {
        return ResponseEntity.ok(loyaltyService.updateConsent(id, request));
    }

    @PostMapping("/{id}/anonymize")
    public ResponseEntity<LoyaltyAccountResponse> anonymize(@PathVariable Long id) {
        return ResponseEntity.ok(loyaltyService.anonymize(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<DeleteResponse> delete(@PathVariable Long id) {
        return ResponseEntity.ok(new DeleteResponse(loyaltyService.delete(id)));
    }
}