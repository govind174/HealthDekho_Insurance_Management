package com.healthdekho.dto.payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaymentHistoryDto(
        Long paymentId,
        Long installmentId,
        Integer installmentNumber,
        String receiptNumber,
        LocalDate paymentDate,
        BigDecimal premiumPaid,
        BigDecimal penaltyPaid,
        BigDecimal totalPaid,
        String paymentMethod,
        String transactionReference,
        LocalDateTime createdAt
) {
}
