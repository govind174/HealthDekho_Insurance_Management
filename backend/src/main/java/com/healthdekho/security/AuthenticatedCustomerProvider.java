package com.healthdekho.security;

import com.healthdekho.entity.Customer;
import com.healthdekho.repository.CustomerRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthenticatedCustomerProvider {

    private final CustomerRepository customerRepository;

    public AuthenticatedCustomerProvider(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public Long getCurrentCustomerId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required.");
        }
        if (authentication.getPrincipal() instanceof CustomerUserDetails details) {
            return details.getCustomerId();
        }
        throw new AccessDeniedException("Invalid authenticated principal.");
    }

    public Customer getCurrentCustomer() {
        Long customerId = getCurrentCustomerId();
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new AccessDeniedException("Authenticated customer account not found."));
    }
}
