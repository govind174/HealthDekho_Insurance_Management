package com.healthdekho.dto.payment;

import java.math.BigDecimal;
import java.util.List;

public record PremiumPaymentResponse(
        String policyNumber,
        BigDecimal totalAmountPaid,
        BigDecimal totalPenaltyPaid,
        BigDecimal policyTotalPaid,
        BigDecimal policyRemainingAmount,
        boolean policyFullyPaid,
        List<PaymentHistoryDto> payments,
        String message
) {
}
