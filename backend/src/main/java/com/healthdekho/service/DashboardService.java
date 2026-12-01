package com.healthdekho.service;

import com.healthdekho.dto.dashboard.DashboardSummaryDto;
import com.healthdekho.dto.policy.CustomerPolicyDto;
import com.healthdekho.entity.*;
import com.healthdekho.repository.CustomerPolicyRepository;
import com.healthdekho.repository.PremiumInstallmentRepository;
import com.healthdekho.security.AuthenticatedCustomerProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final CustomerPolicyRepository customerPolicyRepository;
    private final PremiumInstallmentRepository installmentRepository;
    private final AuthenticatedCustomerProvider authenticatedCustomerProvider;

    public DashboardService(
            CustomerPolicyRepository customerPolicyRepository,
            PremiumInstallmentRepository installmentRepository,
            AuthenticatedCustomerProvider authenticatedCustomerProvider
    ) {
        this.customerPolicyRepository = customerPolicyRepository;
        this.installmentRepository = installmentRepository;
        this.authenticatedCustomerProvider = authenticatedCustomerProvider;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getDashboardSummary() {
        Customer customer = authenticatedCustomerProvider.getCurrentCustomer();
        List<CustomerPolicy> policies = customerPolicyRepository
                .findByCustomerCustomerIdOrderByCreatedAtDesc(customer.getCustomerId());

        if (policies.isEmpty()) {
            return new DashboardSummaryDto(
                    AuthService.toProfileDto(customer),
                    0,
                    BigDecimal.ZERO,
                    null,
                    null,
                    BigDecimal.ZERO,
                    List.of()
            );
        }

        List<Long> policyIds = policies.stream().map(CustomerPolicy::getPolicyId).toList();
        Map<Long, List<PremiumInstallment>> installmentsByPolicy = installmentRepository
                .findByPolicyPolicyIdIn(policyIds)
                .stream()
                .collect(Collectors.groupingBy(pi -> pi.getPolicy().getPolicyId()));

        List<CustomerPolicyDto> policyDtos = policies.stream()
                .map(policy -> toPolicyDto(policy, installmentsByPolicy.getOrDefault(policy.getPolicyId(), Collections.emptyList())))
                .toList();

        BigDecimal totalCoverage = policies.stream()
                .filter(p -> p.getPolicyStatus() == PolicyStatus.ACTIVE)
                .map(CustomerPolicy::getSumInsured)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPremiumPaid = policyDtos.stream()
                .map(CustomerPolicyDto::totalPremiumPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        PremiumInstallment nextDueInstallment = installmentsByPolicy.values().stream()
                .flatMap(List::stream)
                .filter(pi -> pi.getPaymentStatus() != PaymentStatus.PAID)
                .min(Comparator.comparing(PremiumInstallment::getDueDate))
                .orElse(null);

        LocalDate nextDueDate = nextDueInstallment != null ? nextDueInstallment.getDueDate() : null;
        String nextDuePolicyName = nextDueInstallment != null
                ? nextDueInstallment.getPolicy().getProduct().getPolicyName()
                : null;

        return new DashboardSummaryDto(
                AuthService.toProfileDto(customer),
                policyDtos.size(),
                totalCoverage,
                nextDueDate,
                nextDuePolicyName,
                totalPremiumPaid,
                policyDtos
        );
    }

    public static CustomerPolicyDto toPolicyDto(CustomerPolicy policy, List<PremiumInstallment> installments) {
        BigDecimal totalPaid = installments.stream()
                .map(PremiumInstallment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPenalty = installments.stream()
                .map(PremiumInstallment::getPenaltyAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalObligation = policy.getTotalPremiumPayable().add(totalPenalty);
        BigDecimal remaining = totalObligation.subtract(totalPaid).max(BigDecimal.ZERO);

        String paymentSummaryStatus = derivePolicyPaymentStatus(installments);

        return new CustomerPolicyDto(
                policy.getPolicyId(),
                policy.getPolicyNumber(),
                policy.getProduct().getProductId(),
                policy.getProduct().getProductCode(),
                policy.getProduct().getPolicyName(),
                policy.getProduct().getPolicyType(),
                policy.getPolicyTermYears(),
                policy.getPolicyStartDate(),
                policy.getPolicyMaturityDate(),
                policy.getPremiumFrequency(),
                policy.getPremiumAmount(),
                policy.getSumInsured(),
                policy.getTotalPremiumPayable(),
                totalPaid,
                remaining,
                paymentSummaryStatus,
                policy.getPolicyStatus()
        );
    }

    public static String derivePolicyPaymentStatus(List<PremiumInstallment> installments) {
        if (installments.isEmpty()) {
            return "PENDING";
        }
        LocalDate today = LocalDate.now();
        boolean allPaid = installments.stream().allMatch(i -> i.getPaymentStatus() == PaymentStatus.PAID);
        if (allPaid) {
            return "PAID";
        }
        boolean anyOverdue = installments.stream()
                .anyMatch(i -> i.getPaymentStatus() == PaymentStatus.OVERDUE
                        || (i.getPaymentStatus() != PaymentStatus.PAID && today.isAfter(i.getGracePeriodEndDate())));
        if (anyOverdue) {
            return "OVERDUE";
        }
        boolean anyPaidOrPartial = installments.stream()
                .anyMatch(i -> i.getPaymentStatus() == PaymentStatus.PAID
                        || i.getPaymentStatus() == PaymentStatus.PARTIALLY_PAID);
        if (anyPaidOrPartial) {
            return "PARTIALLY_PAID";
        }
        return "PENDING";
    }
}
