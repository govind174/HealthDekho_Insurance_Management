package com.healthdekho.service;

import com.healthdekho.dto.policy.PagedResponseDto;
import com.healthdekho.dto.policy.PolicySearchResultDto;
import com.healthdekho.entity.CustomerPolicy;
import com.healthdekho.entity.PremiumInstallment;
import com.healthdekho.exception.BusinessValidationException;
import com.healthdekho.repository.CustomerPolicyRepository;
import com.healthdekho.repository.PremiumInstallmentRepository;
import com.healthdekho.security.AuthenticatedCustomerProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PolicySearchService {

    private final CustomerPolicyRepository customerPolicyRepository;
    private final PremiumInstallmentRepository installmentRepository;
    private final AuthenticatedCustomerProvider authenticatedCustomerProvider;

    public PolicySearchService(
            CustomerPolicyRepository customerPolicyRepository,
            PremiumInstallmentRepository installmentRepository,
            AuthenticatedCustomerProvider authenticatedCustomerProvider
    ) {
        this.customerPolicyRepository = customerPolicyRepository;
        this.installmentRepository = installmentRepository;
        this.authenticatedCustomerProvider = authenticatedCustomerProvider;
    }

    @Transactional(readOnly = true)
    public PagedResponseDto<PolicySearchResultDto> searchPolicies(
            String customerName,
            String policyNumber,
            LocalDate dateOfBirth,
            int page,
            int size
    ) {
        String cleanName = customerName != null ? customerName.trim() : "";
        String cleanPolicyNumber = policyNumber != null ? policyNumber.trim() : "";
        boolean hasName = !cleanName.isEmpty();
        boolean hasPolicyNo = !cleanPolicyNumber.isEmpty();
        boolean hasDob = dateOfBirth != null;

        if (!hasName && !hasPolicyNo && !hasDob) {
            throw new BusinessValidationException("MISSING_SEARCH_CRITERIA",
                    "Please enter at least one search criterion: Policy Identifier, Customer Name, or Policy Identifier with Date of Birth.");
        }

        if (hasDob && !hasPolicyNo) {
            throw new BusinessValidationException("INVALID_SEARCH_COMBINATION",
                    "Date of Birth search requires a Policy Identifier.");
        }

        if (hasDob && dateOfBirth.isAfter(LocalDate.now())) {
            throw new BusinessValidationException("INVALID_DOB",
                    "Date of birth cannot be in the future.");
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "policyStartDate"));
        Long customerId = authenticatedCustomerProvider.getCurrentCustomerId();

        Page<CustomerPolicy> resultPage;
        if (hasPolicyNo && hasName) {
            resultPage = customerPolicyRepository.searchByCustomerAndCombinedCriteria(
                    customerId, cleanPolicyNumber, cleanName, dateOfBirth, pageable);
        } else if (hasPolicyNo && hasDob) {
            resultPage = customerPolicyRepository.searchByCustomerAndPolicyNumberAndDob(
                    customerId, cleanPolicyNumber, dateOfBirth, pageable);
        } else if (hasPolicyNo) {
            resultPage = customerPolicyRepository.searchByCustomerAndExactPolicyNumber(
                    customerId, cleanPolicyNumber, pageable);
        } else {
            resultPage = customerPolicyRepository.searchByCustomerAndCustomerName(
                    customerId, cleanName, pageable);
        }

        List<CustomerPolicy> policies = resultPage.getContent();
        if (policies.isEmpty()) {
            return new PagedResponseDto<>(
                    List.of(),
                    resultPage.getNumber(),
                    resultPage.getSize(),
                    0,
                    0,
                    true,
                    true
            );
        }

        List<Long> policyIds = policies.stream().map(CustomerPolicy::getPolicyId).toList();
        Map<Long, List<PremiumInstallment>> installmentsByPolicy = installmentRepository
                .findByPolicyPolicyIdIn(policyIds)
                .stream()
                .collect(Collectors.groupingBy(pi -> pi.getPolicy().getPolicyId()));

        List<PolicySearchResultDto> dtos = policies.stream()
                .map(policy -> toSearchResultDto(
                        policy,
                        installmentsByPolicy.getOrDefault(policy.getPolicyId(), Collections.emptyList())
                ))
                .toList();

        return new PagedResponseDto<>(
                dtos,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                resultPage.getTotalPages(),
                resultPage.isFirst(),
                resultPage.isLast()
        );
    }

    private PolicySearchResultDto toSearchResultDto(CustomerPolicy policy, List<PremiumInstallment> installments) {
        BigDecimal totalPaid = installments.stream()
                .map(PremiumInstallment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPenalty = installments.stream()
                .map(PremiumInstallment::getPenaltyAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = policy.getTotalPremiumPayable()
                .add(totalPenalty)
                .subtract(totalPaid)
                .max(BigDecimal.ZERO);

        String paymentStatus = DashboardService.derivePolicyPaymentStatus(installments);

        return new PolicySearchResultDto(
                policy.getPolicyId(),
                policy.getPolicyNumber(),
                policy.getCustomer().getCustomerName(),
                policy.getCustomer().getDateOfBirth(),
                policy.getProduct().getPolicyName(),
                policy.getProduct().getPolicyType(),
                policy.getPolicyTermYears(),
                policy.getPolicyStartDate(),
                policy.getPolicyMaturityDate(),
                policy.getPremiumFrequency(),
                policy.getPremiumAmount(),
                policy.getSumInsured(),
                policy.getTotalPremiumPayable(),
                paymentStatus,
                totalPaid,
                remaining,
                policy.getPolicyStatus()
        );
    }
}
