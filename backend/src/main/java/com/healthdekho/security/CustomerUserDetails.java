package com.healthdekho.security;

import com.healthdekho.entity.Customer;
import com.healthdekho.entity.CustomerStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomerUserDetails implements UserDetails {

    private final Customer customer;
    private final String passwordHash;

    public CustomerUserDetails(Customer customer, String passwordHash) {
        this.customer = customer;
        this.passwordHash = passwordHash;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Long getCustomerId() {
        return customer.getCustomerId();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return customer.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return customer.getStatus() == CustomerStatus.ACTIVE;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return customer.getStatus() == CustomerStatus.ACTIVE;
    }
}
