package com.healthdekho.entity;

import java.time.LocalDate;

public enum PremiumFrequency {
    MONTHLY,
    QUARTERLY,
    HALF_YEARLY,
    YEARLY;

    public int periodsPerYear() {
        return switch (this) {
            case MONTHLY -> 12;
            case QUARTERLY -> 4;
            case HALF_YEARLY -> 2;
            case YEARLY -> 1;
        };
    }

    public int monthsPerPeriod() {
        return switch (this) {
            case MONTHLY -> 1;
            case QUARTERLY -> 3;
            case HALF_YEARLY -> 6;
            case YEARLY -> 12;
        };
    }

    public LocalDate dueDateForInstallment(LocalDate policyStartDate, int installmentNumber) {
        long monthsOffset = (long) (installmentNumber - 1) * monthsPerPeriod();
        return policyStartDate.plusMonths(monthsOffset);
    }
}
