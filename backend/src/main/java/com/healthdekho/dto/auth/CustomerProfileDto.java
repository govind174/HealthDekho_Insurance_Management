package com.healthdekho.dto.auth;

import java.time.LocalDate;

public record CustomerProfileDto(
        Long customerId,
        String customerName,
        LocalDate dateOfBirth,
        int age,
        String email,
        String phoneNumber,
        String address,
        String status
) {
}
