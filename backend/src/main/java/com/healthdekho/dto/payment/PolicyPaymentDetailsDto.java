package com.healthdekho.dto.payment;

import com.healthdekho.entity.PolicyStatus;
import com.healthdekho.entity.PremiumFrequency;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PolicyPaymentDetailsDto(
        Long policyId,
        String policyNumber,
        String customerName,
        String policyName,
        String policyType,
        Integer policyTermYears,
        LocalDate policyStartDate,
        LocalDate policyMaturityDate,
        PremiumFrequency premiumFrequency,
        BigDecimal sumInsured,
        BigDecimal totalPremiumPayable,
        BigDecimal totalPremiumPaid,
        BigDecimal totalRemainingAmount,
        PolicyStatus policyStatus,
        boolean fullyPaid,
        List<InstallmentDto> installments,
        List<PaymentHistoryDto> paymentHistory
) {
}
