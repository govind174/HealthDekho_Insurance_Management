package com.healthdekho.service;

import com.healthdekho.config.JwtProperties;
import com.healthdekho.dto.auth.*;
import com.healthdekho.entity.Customer;
import com.healthdekho.entity.CustomerStatus;
import com.healthdekho.exception.BusinessValidationException;
import com.healthdekho.exception.DuplicateResourceException;
import com.healthdekho.repository.CustomerRepository;
import com.healthdekho.security.AuthenticatedCustomerProvider;
import com.healthdekho.security.CustomerUserDetails;
import com.healthdekho.security.CustomerUserDetailsService;
import com.healthdekho.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final CustomerRepository customerRepository;
    private final CustomerUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final AuthenticatedCustomerProvider authenticatedCustomerProvider;

    public AuthService(
            AuthenticationManager authenticationManager,
            CustomerRepository customerRepository,
            CustomerUserDetailsService userDetailsService,
            JwtService jwtService,
            JwtProperties jwtProperties,
            AuthenticatedCustomerProvider authenticatedCustomerProvider
    ) {
        this.authenticationManager = authenticationManager;
        this.customerRepository = customerRepository;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.authenticatedCustomerProvider = authenticatedCustomerProvider;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password())
        );
        if (authentication.getPrincipal() instanceof CustomerUserDetails userDetails) {
            String token = jwtService.generateToken(userDetails);
            return new AuthResponse(token, "Bearer", jwtProperties.expirationSeconds(), toProfileDto(userDetails.getCustomer()));
        }
        throw new IllegalStateException("Unexpected authentication principal type.");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!userDetailsService.matchesSharedPassword(request.password())) {
            throw new BadCredentialsException("Invalid email or password.");
        }
        String normalizedEmail = request.email().trim().toLowerCase();
        if (customerRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("EMAIL_EXISTS", "An account with this email already exists.");
        }
        if (request.dateOfBirth().isAfter(LocalDate.now())) {
            throw new BusinessValidationException("INVALID_DOB", "Date of birth cannot be in the future.");
        }

        Customer customer = new Customer();
        customer.setCustomerName(request.customerName().trim());
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setEmail(normalizedEmail);
        customer.setPhoneNumber(request.phoneNumber().trim());
        customer.setAddress(request.address() != null ? request.address().trim() : null);
        customer.setStatus(CustomerStatus.ACTIVE);

        Customer saved = customerRepository.save(customer);
        CustomerUserDetails userDetails = userDetailsService.forCustomer(saved);
        String token = jwtService.generateToken(userDetails);
        return new AuthResponse(token, "Bearer", jwtProperties.expirationSeconds(), toProfileDto(saved));
    }

    @Transactional(readOnly = true)
    public CustomerProfileDto getCurrentProfile() {
        Customer customer = authenticatedCustomerProvider.getCurrentCustomer();
        return toProfileDto(customer);
    }

    public static CustomerProfileDto toProfileDto(Customer customer) {
        int age = Period.between(customer.getDateOfBirth(), LocalDate.now()).getYears();
        return new CustomerProfileDto(
                customer.getCustomerId(),
                customer.getCustomerName(),
                customer.getDateOfBirth(),
                age,
                customer.getEmail(),
                customer.getPhoneNumber(),
                customer.getAddress(),
                customer.getStatus().name()
        );
    }
}
