package com.healthdekho.controller;

import com.healthdekho.dto.policy.*;
import com.healthdekho.service.PolicyRegistrationService;
import com.healthdekho.service.PolicySearchService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyRegistrationService registrationService;
    private final PolicySearchService searchService;

    public PolicyController(
            PolicyRegistrationService registrationService,
            PolicySearchService searchService
    ) {
        this.registrationService = registrationService;
        this.searchService = searchService;
    }

    @GetMapping("/registration-preview")
    public ResponseEntity<PolicyRegistrationPreviewDto> previewRegistration(
            @RequestParam String productCode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate
    ) {
        return ResponseEntity.ok(registrationService.previewRegistration(productCode, startDate));
    }

    @PostMapping("/register")
    public ResponseEntity<CustomerPolicyDto> registerPolicy(@Valid @RequestBody PolicyRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.registerPolicy(request));
    }

    @GetMapping("/search")
    public ResponseEntity<PagedResponseDto<PolicySearchResultDto>> searchPolicies(
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) String policyNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(searchService.searchPolicies(customerName, policyNumber, dateOfBirth, page, size));
    }
}
