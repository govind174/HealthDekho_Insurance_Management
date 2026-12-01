package com.healthdekho.controller;

import com.healthdekho.dto.payment.PolicyPaymentDetailsDto;
import com.healthdekho.dto.payment.PremiumPaymentRequest;
import com.healthdekho.dto.payment.PremiumPaymentResponse;
import com.healthdekho.service.PremiumPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PremiumPaymentController {

    private final PremiumPaymentService paymentService;

    public PremiumPaymentController(PremiumPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/policy/{policyNumber}")
    public ResponseEntity<PolicyPaymentDetailsDto> getPolicyPaymentDetails(@PathVariable String policyNumber) {
        return ResponseEntity.ok(paymentService.getPolicyPaymentDetails(policyNumber));
    }

    @PostMapping("/pay")
    public ResponseEntity<PremiumPaymentResponse> processPayment(@Valid @RequestBody PremiumPaymentRequest request) {
        return ResponseEntity.ok(paymentService.processPayment(request));
    }
}
