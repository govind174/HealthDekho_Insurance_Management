package com.healthdekho.dto.dashboard;

import com.healthdekho.dto.auth.CustomerProfileDto;
import com.healthdekho.dto.policy.CustomerPolicyDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardSummaryDto(
        CustomerProfileDto customer,
        int totalPolicies,
        BigDecimal totalCoverage,
        LocalDate nextPremiumDueDate,
        String nextPremiumDuePolicyName,
        BigDecimal totalPremiumPaid,
        List<CustomerPolicyDto> policies
) {
}
