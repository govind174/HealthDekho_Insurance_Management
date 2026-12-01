package com.healthdekho.dto.payment;

import com.healthdekho.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public record InstallmentDto(
        Long installmentId,
        Integer installmentNumber,
        LocalDate dueDate,
        LocalDate gracePeriodEndDate,
        YearMonth billingPeriod,
        BigDecimal premiumAmount,
        BigDecimal penaltyAmount,
        BigDecimal applicablePenalty,
        BigDecimal amountPaid,
        BigDecimal outstandingAmount,
        PaymentStatus paymentStatus,
        boolean eligibleForPayment,
        boolean pastGracePeriod
) {
}
