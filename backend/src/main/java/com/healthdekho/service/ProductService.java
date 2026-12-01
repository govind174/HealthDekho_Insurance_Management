package com.healthdekho.service;

import com.healthdekho.dto.product.InsuranceProductDto;
import com.healthdekho.entity.Customer;
import com.healthdekho.entity.InsuranceProduct;
import com.healthdekho.entity.PremiumFrequency;
import com.healthdekho.exception.ResourceNotFoundException;
import com.healthdekho.repository.CustomerPolicyRepository;
import com.healthdekho.repository.InsuranceProductRepository;
import com.healthdekho.security.AuthenticatedCustomerProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final InsuranceProductRepository productRepository;
    private final CustomerPolicyRepository customerPolicyRepository;
    private final AuthenticatedCustomerProvider authenticatedCustomerProvider;

    public ProductService(
            InsuranceProductRepository productRepository,
            CustomerPolicyRepository customerPolicyRepository,
            AuthenticatedCustomerProvider authenticatedCustomerProvider
    ) {
        this.productRepository = productRepository;
        this.customerPolicyRepository = customerPolicyRepository;
        this.authenticatedCustomerProvider = authenticatedCustomerProvider;
    }

    @Transactional(readOnly = true)
    public List<InsuranceProductDto> getAvailableProductsForCurrentCustomer(
            String policyType,
            PremiumFrequency frequency,
            Integer termYears
    ) {
        Customer customer = authenticatedCustomerProvider.getCurrentCustomer();
        int customerAge = Period.between(customer.getDateOfBirth(), LocalDate.now()).getYears();

        Set<Long> registeredProductIds = customerPolicyRepository
                .findByCustomerCustomerIdOrderByCreatedAtDesc(customer.getCustomerId())
                .stream()
                .map(cp -> cp.getProduct().getProductId())
                .collect(Collectors.toSet());

        return productRepository.findByActiveTrueOrderByProductIdAsc()
                .stream()
                .filter(product -> !registeredProductIds.contains(product.getProductId()))
                .filter(product -> policyType == null || policyType.isBlank()
                        || product.getPolicyType().equalsIgnoreCase(policyType.trim()))
                .filter(product -> frequency == null || product.getPremiumFrequency() == frequency)
                .filter(product -> termYears == null || product.getPolicyTermYears().equals(termYears))
                .map(product -> toDto(product, customerAge))
                .toList();
    }

    @Transactional(readOnly = true)
    public InsuranceProductDto getProductByCode(String productCode) {
        Customer customer = authenticatedCustomerProvider.getCurrentCustomer();
        int customerAge = Period.between(customer.getDateOfBirth(), LocalDate.now()).getYears();
        InsuranceProduct product = productRepository.findByProductCodeIgnoreCaseAndActiveTrue(productCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Active insurance product not found: " + productCode));
        return toDto(product, customerAge);
    }

    public static InsuranceProductDto toDto(InsuranceProduct product, int customerAge) {
        int minAge = product.getMinEntryAge() != null ? product.getMinEntryAge() : 18;
        int maxAge = product.getMaxEntryAge() != null ? product.getMaxEntryAge() : 65;
        boolean ageEligible = customerAge >= minAge && customerAge <= maxAge;
        return new InsuranceProductDto(
                product.getProductId(),
                product.getProductCode(),
                product.getPolicyName(),
                product.getPolicyType(),
                product.getPolicyTermYears(),
                product.getSumInsured(),
                product.getPremiumFrequency(),
                product.getPremiumAmount(),
                minAge,
                maxAge,
                product.getDescription(),
                product.getActive(),
                ageEligible
        );
    }
}
