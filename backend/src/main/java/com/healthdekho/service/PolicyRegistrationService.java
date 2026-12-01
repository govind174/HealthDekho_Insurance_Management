package com.healthdekho.service;

import com.healthdekho.dto.policy.CustomerPolicyDto;
import com.healthdekho.dto.policy.PolicyRegistrationPreviewDto;
import com.healthdekho.dto.policy.PolicyRegistrationRequest;
import com.healthdekho.entity.*;
import com.healthdekho.exception.BusinessValidationException;
import com.healthdekho.exception.DuplicateResourceException;
import com.healthdekho.exception.ResourceNotFoundException;
import com.healthdekho.repository.CustomerPolicyRepository;
import com.healthdekho.repository.InsuranceProductRepository;
import com.healthdekho.repository.PremiumInstallmentRepository;
import com.healthdekho.security.AuthenticatedCustomerProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

@Service
public class PolicyRegistrationService {

    private final InsuranceProductRepository productRepository;
    private final CustomerPolicyRepository customerPolicyRepository;
    private final PremiumInstallmentRepository installmentRepository;
    private final AuthenticatedCustomerProvider authenticatedCustomerProvider;

    public PolicyRegistrationService(
            InsuranceProductRepository productRepository,
            CustomerPolicyRepository customerPolicyRepository,
            PremiumInstallmentRepository installmentRepository,
            AuthenticatedCustomerProvider authenticatedCustomerProvider
    ) {
        this.productRepository = productRepository;
        this.customerPolicyRepository = customerPolicyRepository;
        this.installmentRepository = installmentRepository;
        this.authenticatedCustomerProvider = authenticatedCustomerProvider;
    }

    @Transactional(readOnly = true)
    public PolicyRegistrationPreviewDto previewRegistration(String productCode, LocalDate requestedStartDate) {
        Customer customer = authenticatedCustomerProvider.getCurrentCustomer();
        InsuranceProduct product = productRepository.findByProductCodeIgnoreCaseAndActiveTrue(productCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Active insurance product not found: " + productCode));

        LocalDate startDate = requestedStartDate != null ? requestedStartDate : LocalDate.now();
        LocalDate maturityDate = startDate.plusYears(product.getPolicyTermYears());
        int installmentCount = product.getPolicyTermYears() * product.getPremiumFrequency().periodsPerYear();
        BigDecimal totalPremiumPayable = product.getPremiumAmount().multiply(BigDecimal.valueOf(installmentCount));

        int age = Period.between(customer.getDateOfBirth(), LocalDate.now()).getYears();
        int minAge = product.getMinEntryAge() != null ? product.getMinEntryAge() : 18;
        int maxAge = product.getMaxEntryAge() != null ? product.getMaxEntryAge() : 65;

        boolean dobValid = !customer.getDateOfBirth().isAfter(LocalDate.now());
        boolean ageEligible = dobValid && age >= minAge && age <= maxAge;
        boolean alreadyRegistered = customerPolicyRepository
                .existsByCustomerCustomerIdAndProductProductId(customer.getCustomerId(), product.getProductId());

        String message;
        boolean eligible = true;
        if (!dobValid) {
            eligible = false;
            message = "Customer date of birth cannot be in the future.";
        } else if (alreadyRegistered) {
            eligible = false;
            message = "You have already registered a policy for this product.";
        } else if (!ageEligible) {
            eligible = false;
            message = String.format("Customer age (%d) is outside the eligible entry age range (%d - %d years).", age, minAge, maxAge);
        } else {
            message = String.format("Eligible to register. Your age (%d) is within the allowed range (%d - %d years).", age, minAge, maxAge);
        }

        return new PolicyRegistrationPreviewDto(
                AuthService.toProfileDto(customer),
                ProductService.toDto(product, age),
                startDate,
                maturityDate,
                installmentCount,
                totalPremiumPayable,
                eligible,
                alreadyRegistered,
                ageEligible,
                message
        );
    }

    @Transactional
    public CustomerPolicyDto registerPolicy(PolicyRegistrationRequest request) {
        Customer customer = authenticatedCustomerProvider.getCurrentCustomer();
        LocalDate today = LocalDate.now();

        if (customer.getDateOfBirth() == null || customer.getDateOfBirth().isAfter(today)) {
            throw new BusinessValidationException("INVALID_DOB", "Customer date of birth cannot be in the future.");
        }

        InsuranceProduct product = productRepository.findByProductCodeIgnoreCaseAndActiveTrue(request.productCode().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Active insurance product not found: " + request.productCode()));

        if (customerPolicyRepository.existsByCustomerCustomerIdAndProductProductId(customer.getCustomerId(), product.getProductId())) {
            throw new DuplicateResourceException(
                    "DUPLICATE_POLICY_REGISTRATION",
                    "You have already registered a policy for product " + product.getProductCode() + "."
            );
        }

        int customerAge = Period.between(customer.getDateOfBirth(), today).getYears();
        int minAge = product.getMinEntryAge() != null ? product.getMinEntryAge() : 18;
        int maxAge = product.getMaxEntryAge() != null ? product.getMaxEntryAge() : 65;
        if (customerAge < minAge || customerAge > maxAge) {
            throw new BusinessValidationException(
                    "AGE_ELIGIBILITY_FAILED",
                    String.format("Customer age (%d) must be between %d and %d years for %s.", customerAge, minAge, maxAge, product.getPolicyName())
            );
        }

        if (product.getPolicyTermYears() <= 0
                || product.getPremiumAmount().compareTo(BigDecimal.ZERO) <= 0
                || product.getSumInsured().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("INVALID_PRODUCT_TERMS", "Product term, premium amount, and sum insured must be positive.");
        }

        LocalDate startDate = request.policyStartDate() != null ? request.policyStartDate() : today;
        LocalDate maturityDate = startDate.plusYears(product.getPolicyTermYears());
        if (!maturityDate.isAfter(startDate)) {
            throw new BusinessValidationException("INVALID_POLICY_DATES", "Policy maturity date must be after policy start date.");
        }

        int installmentCount = product.getPolicyTermYears() * product.getPremiumFrequency().periodsPerYear();
        BigDecimal totalPremiumPayable = product.getPremiumAmount().multiply(BigDecimal.valueOf(installmentCount));

        CustomerPolicy policy = new CustomerPolicy();
        policy.setPolicyNumber(generateUniquePolicyNumber(startDate));
        policy.setCustomer(customer);
        policy.setProduct(product);
        policy.setPolicyStartDate(startDate);
        policy.setPolicyMaturityDate(maturityDate);
        policy.setPolicyTermYears(product.getPolicyTermYears());
        policy.setPremiumFrequency(product.getPremiumFrequency());
        policy.setPremiumAmount(product.getPremiumAmount());
        policy.setSumInsured(product.getSumInsured());
        policy.setTotalPremiumPayable(totalPremiumPayable);
        policy.setPolicyStatus(PolicyStatus.ACTIVE);

        CustomerPolicy savedPolicy = customerPolicyRepository.save(policy);

        List<PremiumInstallment> schedule = IntStream.rangeClosed(1, installmentCount)
                .mapToObj(installmentNo -> buildInstallment(savedPolicy, installmentNo, today))
                .toList();
        List<PremiumInstallment> savedInstallments = installmentRepository.saveAll(schedule);

        return DashboardService.toPolicyDto(savedPolicy, savedInstallments);
    }

    private PremiumInstallment buildInstallment(CustomerPolicy policy, int installmentNumber, LocalDate today) {
        LocalDate dueDate = policy.getPremiumFrequency().dueDateForInstallment(policy.getPolicyStartDate(), installmentNumber);
        LocalDate gracePeriodEndDate = dueDate.plusMonths(1);

        PremiumInstallment installment = new PremiumInstallment();
        installment.setPolicy(policy);
        installment.setInstallmentNumber(installmentNumber);
        installment.setDueDate(dueDate);
        installment.setGracePeriodEndDate(gracePeriodEndDate);
        installment.setPremiumAmount(policy.getPremiumAmount());
        installment.setPenaltyAmount(BigDecimal.ZERO);
        installment.setAmountPaid(BigDecimal.ZERO);
        installment.setPaymentStatus(today.isAfter(gracePeriodEndDate) ? PaymentStatus.OVERDUE : PaymentStatus.PENDING);
        return installment;
    }

    private String generateUniquePolicyNumber(LocalDate startDate) {
        long seq = customerPolicyRepository.nextSequenceHint();
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return String.format("HDK-%d-%04d-%s", startDate.getYear(), 1000 + seq, suffix);
    }
}
