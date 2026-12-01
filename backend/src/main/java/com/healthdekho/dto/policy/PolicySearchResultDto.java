package com.healthdekho.dto.policy;

import com.healthdekho.entity.PolicyStatus;
import com.healthdekho.entity.PremiumFrequency;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PolicySearchResultDto(
        Long policyId,
        String policyNumber,
        String customerName,
        LocalDate dateOfBirth,
        String policyName,
        String policyType,
        Integer policyTermYears,
        LocalDate policyStartDate,
        LocalDate policyMaturityDate,
        PremiumFrequency premiumFrequency,
        BigDecimal premiumAmount,
        BigDecimal sumInsured,
        BigDecimal totalPremiumPayable,
        String premiumPaymentStatus,
        BigDecimal totalPremiumPaid,
        BigDecimal remainingPremium,
        PolicyStatus policyStatus
) {
}
