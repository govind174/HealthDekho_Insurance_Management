package com.healthdekho.dto.payment;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record PremiumPaymentRequest(
        @NotBlank(message = "Policy identifier is required")
        String policyNumber,

        @NotEmpty(message = "At least one installment must be selected")
        List<Long> installmentIds,

        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
        BigDecimal amount,

        @NotBlank(message = "Payment method is required")
        String paymentMethod,

        @Size(max = 100, message = "Transaction reference must not exceed 100 characters")
        String transactionReference
) {
}
