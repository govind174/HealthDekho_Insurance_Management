package com.healthdekho.security;

import com.healthdekho.entity.Customer;
import com.healthdekho.repository.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerUserDetailsService implements UserDetailsService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final String sharedPasswordHash;

    public CustomerUserDetailsService(
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            @Value("${INSURANCE_ADMIN_PASSWORD}") String sharedPassword
    ) {
        if (sharedPassword.isBlank()) {
            throw new IllegalArgumentException("INSURANCE_ADMIN_PASSWORD must be configured.");
        }
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.sharedPasswordHash = passwordEncoder.encode(sharedPassword);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Customer customer = customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password."));
        return forCustomer(customer);
    }

    public CustomerUserDetails forCustomer(Customer customer) {
        return new CustomerUserDetails(customer, sharedPasswordHash);
    }

    public boolean matchesSharedPassword(String password) {
        return passwordEncoder.matches(password, sharedPasswordHash);
    }
}
