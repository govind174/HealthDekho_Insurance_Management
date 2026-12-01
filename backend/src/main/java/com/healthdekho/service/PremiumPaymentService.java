package com.healthdekho.service;

import com.healthdekho.dto.payment.*;
import com.healthdekho.entity.*;
import com.healthdekho.exception.BusinessValidationException;
import com.healthdekho.exception.DuplicateResourceException;
import com.healthdekho.exception.ResourceNotFoundException;
import com.healthdekho.repository.CustomerPolicyRepository;
import com.healthdekho.repository.PremiumInstallmentRepository;
import com.healthdekho.repository.PremiumPaymentRepository;
import com.healthdekho.security.AuthenticatedCustomerProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class PremiumPaymentService {

    private static final BigDecimal LATE_PENALTY_RATE = new BigDecimal("0.10");
    private static final Set<String> ALLOWED_METHODS = Set.of("UPI", "CARD", "NET_BANKING", "CREDIT_CARD", "DEBIT_CARD");

    private final CustomerPolicyRepository customerPolicyRepository;
    private final PremiumInstallmentRepository installmentRepository;
    private final PremiumPaymentRepository paymentRepository;
    private final AuthenticatedCustomerProvider authenticatedCustomerProvider;

    public PremiumPaymentService(
            CustomerPolicyRepository customerPolicyRepository,
            PremiumInstallmentRepository installmentRepository,
            PremiumPaymentRepository paymentRepository,
            AuthenticatedCustomerProvider authenticatedCustomerProvider
    ) {
        this.customerPolicyRepository = customerPolicyRepository;
        this.installmentRepository = installmentRepository;
        this.paymentRepository = paymentRepository;
        this.authenticatedCustomerProvider = authenticatedCustomerProvider;
    }

    @Transactional(readOnly = true)
    public PolicyPaymentDetailsDto getPolicyPaymentDetails(String policyNumber) {
        if (policyNumber == null || policyNumber.isBlank()) {
            throw new BusinessValidationException("INVALID_POLICY_NUMBER", "Policy identifier is required.");
        }
        Long customerId = authenticatedCustomerProvider.getCurrentCustomerId();
        CustomerPolicy policy = customerPolicyRepository
                .findByPolicyNumberIgnoreCaseAndCustomerCustomerId(policyNumber.trim(), customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found for identifier: " + policyNumber));

        List<PremiumInstallment> installments = installmentRepository
                .findByPolicyPolicyIdOrderByInstallmentNumberAsc(policy.getPolicyId());
        List<PremiumPayment> history = paymentRepository.findByPolicyIdOrderByDateDesc(policy.getPolicyId());

        LocalDate today = LocalDate.now();
        List<InstallmentDto> installmentDtos = installments.stream()
                .map(inst -> toInstallmentDto(inst, today))
                .toList();

        List<PaymentHistoryDto> historyDtos = history.stream()
                .map(PremiumPaymentService::toPaymentHistoryDto)
                .toList();

        BigDecimal totalPaid = installments.stream()
                .map(PremiumInstallment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPenalty = installments.stream()
                .map(inst -> computeEffectivePenalty(inst, today))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRemaining = policy.getTotalPremiumPayable()
                .add(totalPenalty)
                .subtract(totalPaid)
                .max(BigDecimal.ZERO);

        boolean fullyPaid = !installments.isEmpty()
                && installments.stream().allMatch(i -> i.getPaymentStatus() == PaymentStatus.PAID);

        return new PolicyPaymentDetailsDto(
                policy.getPolicyId(),
                policy.getPolicyNumber(),
                policy.getCustomer().getCustomerName(),
                policy.getProduct().getPolicyName(),
                policy.getProduct().getPolicyType(),
                policy.getPolicyTermYears(),
                policy.getPolicyStartDate(),
                policy.getPolicyMaturityDate(),
                policy.getPremiumFrequency(),
                policy.getSumInsured(),
                policy.getTotalPremiumPayable(),
                totalPaid,
                totalRemaining,
                policy.getPolicyStatus(),
                fullyPaid,
                installmentDtos,
                historyDtos
        );
    }

    @Transactional
    public PremiumPaymentResponse processPayment(PremiumPaymentRequest request) {
        Long customerId = authenticatedCustomerProvider.getCurrentCustomerId();
        LocalDate paymentDate = LocalDate.now();

        String normalizedMethod = request.paymentMethod().trim().toUpperCase();
        if (!ALLOWED_METHODS.contains(normalizedMethod)) {
            throw new BusinessValidationException("INVALID_PAYMENT_METHOD",
                    "Payment method must be one of: UPI, CARD, NET_BANKING, CREDIT_CARD, DEBIT_CARD.");
        }

        String providedTxRef = request.transactionReference() != null ? request.transactionReference().trim() : "";
        if (!providedTxRef.isEmpty() && paymentRepository.existsByTransactionReferenceIgnoreCase(providedTxRef)) {
            throw new DuplicateResourceException("DUPLICATE_TRANSACTION_REFERENCE",
                    "Transaction reference '" + providedTxRef + "' has already been processed.");
        }

        CustomerPolicy policy = customerPolicyRepository
                .findByPolicyNumberIgnoreCaseAndCustomerCustomerId(request.policyNumber().trim(), customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found for identifier: " + request.policyNumber()));

        List<Long> distinctInstallmentIds = request.installmentIds().stream().distinct().toList();
        List<PremiumInstallment> selectedInstallments = installmentRepository
                .findByPolicyIdAndIdsForUpdate(policy.getPolicyId(), distinctInstallmentIds);

        if (selectedInstallments.size() != distinctInstallmentIds.size()) {
            throw new BusinessValidationException("INVALID_INSTALLMENT_SELECTION",
                    "One or more selected installments do not belong to the specified policy.");
        }

        for (PremiumInstallment inst : selectedInstallments) {
            boolean eligible = switch (inst.getPaymentStatus()) {
                case PAID -> false;
                case PENDING, PARTIALLY_PAID, OVERDUE -> true;
            };
            if (!eligible) {
                throw new DuplicateResourceException("INSTALLMENT_ALREADY_PAID",
                        "Installment #" + inst.getInstallmentNumber() + " is already fully paid.");
            }
        }

        BigDecimal totalRemainingSelected = BigDecimal.ZERO;
        Map<Long, BigDecimal> effectivePenalties = new HashMap<>();
        for (PremiumInstallment inst : selectedInstallments) {
            BigDecimal penalty = computeEffectivePenalty(inst, paymentDate);
            effectivePenalties.put(inst.getInstallmentId(), penalty);
            BigDecimal instRemaining = inst.getPremiumAmount().add(penalty).subtract(inst.getAmountPaid()).max(BigDecimal.ZERO);
            totalRemainingSelected = totalRemainingSelected.add(instRemaining);
        }

        if (request.amount().compareTo(totalRemainingSelected) > 0) {
            throw new BusinessValidationException("OVERPAYMENT_NOT_ALLOWED",
                    String.format("Payment amount (₹%s) exceeds the total outstanding balance (₹%s) for the selected installments.",
                            request.amount().setScale(2, RoundingMode.HALF_UP),
                            totalRemainingSelected.setScale(2, RoundingMode.HALF_UP)));
        }

        BigDecimal remainingToAllocate = request.amount().setScale(2, RoundingMode.HALF_UP);
        List<PremiumPayment> savedPayments = new ArrayList<>();
        BigDecimal totalPenaltyPaidNow = BigDecimal.ZERO;
        int index = 0;

        for (PremiumInstallment inst : selectedInstallments) {
            if (remainingToAllocate.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            index++;

            BigDecimal effectivePenalty = effectivePenalties.get(inst.getInstallmentId());
            inst.setPenaltyAmount(effectivePenalty);

            BigDecimal alreadyPaidPenalty = inst.getAmountPaid().min(effectivePenalty);
            BigDecimal alreadyPaidPremium = inst.getAmountPaid().subtract(alreadyPaidPenalty).max(BigDecimal.ZERO);

            BigDecimal remainingPenalty = effectivePenalty.subtract(alreadyPaidPenalty).max(BigDecimal.ZERO);
            BigDecimal remainingPremium = inst.getPremiumAmount().subtract(alreadyPaidPremium).max(BigDecimal.ZERO);
            BigDecimal instOutstanding = remainingPremium.add(remainingPenalty);

            if (instOutstanding.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal allocated = remainingToAllocate.min(instOutstanding);
            BigDecimal penaltyPaidNow;
            BigDecimal premiumPaidNow;

            if (allocated.compareTo(instOutstanding) == 0) {
                penaltyPaidNow = remainingPenalty;
                premiumPaidNow = remainingPremium;
            } else if (remainingPenalty.compareTo(BigDecimal.ZERO) == 0) {
                penaltyPaidNow = BigDecimal.ZERO;
                premiumPaidNow = allocated;
            } else {
                // Proportional split on partial overdue payment preserves positive premium_paid constraint
                penaltyPaidNow = allocated.multiply(remainingPenalty)
                        .divide(instOutstanding, 2, RoundingMode.HALF_UP);
                premiumPaidNow = allocated.subtract(penaltyPaidNow);
                if (premiumPaidNow.compareTo(BigDecimal.ZERO) <= 0) {
                    premiumPaidNow = new BigDecimal("0.01").min(allocated);
                    penaltyPaidNow = allocated.subtract(premiumPaidNow);
                }
            }

            inst.setAmountPaid(inst.getAmountPaid().add(allocated));
            BigDecimal newTotalObligation = inst.getPremiumAmount().add(effectivePenalty);
            inst.setPaymentStatus(inst.getAmountPaid().compareTo(newTotalObligation) >= 0
                    ? PaymentStatus.PAID
                    : PaymentStatus.PARTIALLY_PAID);
            installmentRepository.save(inst);

            String txRef = providedTxRef.isEmpty()
                    ? generateTransactionRef()
                    : (selectedInstallments.size() == 1 ? providedTxRef : providedTxRef + "-" + index);

            if (paymentRepository.existsByTransactionReferenceIgnoreCase(txRef)) {
                throw new DuplicateResourceException("DUPLICATE_TRANSACTION_REFERENCE",
                        "Transaction reference '" + txRef + "' already exists.");
            }

            PremiumPayment payment = new PremiumPayment();
            payment.setInstallment(inst);
            payment.setReceiptNumber(generateReceiptNumber());
            payment.setPaymentDate(paymentDate);
            payment.setPremiumPaid(premiumPaidNow);
            payment.setPenaltyPaid(penaltyPaidNow);
            payment.setPaymentMethod(normalizedMethod);
            payment.setTransactionReference(txRef);

            savedPayments.add(paymentRepository.save(payment));
            totalPenaltyPaidNow = totalPenaltyPaidNow.add(penaltyPaidNow);
            remainingToAllocate = remainingToAllocate.subtract(allocated);
        }

        List<PremiumInstallment> allInstallments = installmentRepository
                .findByPolicyPolicyIdOrderByInstallmentNumberAsc(policy.getPolicyId());

        BigDecimal policyTotalPaid = allInstallments.stream()
                .map(PremiumInstallment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal policyTotalPenalty = allInstallments.stream()
                .map(inst -> computeEffectivePenalty(inst, paymentDate))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal policyRemaining = policy.getTotalPremiumPayable()
                .add(policyTotalPenalty)
                .subtract(policyTotalPaid)
                .max(BigDecimal.ZERO);

        boolean fullyPaid = allInstallments.stream().allMatch(i -> i.getPaymentStatus() == PaymentStatus.PAID);

        List<PaymentHistoryDto> paymentDtos = savedPayments.stream()
                .map(PremiumPaymentService::toPaymentHistoryDto)
                .toList();

        return new PremiumPaymentResponse(
                policy.getPolicyNumber(),
                request.amount().setScale(2, RoundingMode.HALF_UP),
                totalPenaltyPaidNow,
                policyTotalPaid,
                policyRemaining,
                fullyPaid,
                paymentDtos,
                fullyPaid
                        ? "Payment recorded successfully. All installments for this policy are now fully paid."
                        : "Payment recorded successfully."
        );
    }

    private InstallmentDto toInstallmentDto(PremiumInstallment inst, LocalDate today) {
        BigDecimal effectivePenalty = computeEffectivePenalty(inst, today);
        boolean pastGrace = today.isAfter(inst.getGracePeriodEndDate());

        PaymentStatus effectiveStatus = switch (inst.getPaymentStatus()) {
            case PAID -> PaymentStatus.PAID;
            case PARTIALLY_PAID -> pastGrace ? PaymentStatus.OVERDUE : PaymentStatus.PARTIALLY_PAID;
            case PENDING, OVERDUE -> pastGrace ? PaymentStatus.OVERDUE : PaymentStatus.PENDING;
        };

        BigDecimal totalDue = inst.getPremiumAmount().add(effectivePenalty);
        BigDecimal outstanding = totalDue.subtract(inst.getAmountPaid()).max(BigDecimal.ZERO);
        boolean eligible = effectiveStatus != PaymentStatus.PAID && outstanding.compareTo(BigDecimal.ZERO) > 0;

        return new InstallmentDto(
                inst.getInstallmentId(),
                inst.getInstallmentNumber(),
                inst.getDueDate(),
                inst.getGracePeriodEndDate(),
                YearMonth.from(inst.getDueDate()),
                inst.getPremiumAmount(),
                inst.getPenaltyAmount(),
                effectivePenalty,
                inst.getAmountPaid(),
                outstanding,
                effectiveStatus,
                eligible,
                pastGrace
        );
    }

    public static BigDecimal computeEffectivePenalty(PremiumInstallment inst, LocalDate asOfDate) {
        if (inst.getPaymentStatus() == PaymentStatus.PAID) {
            return inst.getPenaltyAmount();
        }
        if (inst.getPenaltyAmount().compareTo(BigDecimal.ZERO) > 0) {
            return inst.getPenaltyAmount();
        }
        if (asOfDate.isAfter(inst.getGracePeriodEndDate())) {
            BigDecimal outstandingScheduled = inst.getPremiumAmount()
                    .subtract(inst.getAmountPaid())
                    .max(BigDecimal.ZERO);
            return outstandingScheduled.multiply(LATE_PENALTY_RATE).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    public static PaymentHistoryDto toPaymentHistoryDto(PremiumPayment payment) {
        return new PaymentHistoryDto(
                payment.getPaymentId(),
                payment.getInstallment().getInstallmentId(),
                payment.getInstallment().getInstallmentNumber(),
                payment.getReceiptNumber(),
                payment.getPaymentDate(),
                payment.getPremiumPaid(),
                payment.getPenaltyPaid(),
                payment.getPremiumPaid().add(payment.getPenaltyPaid()),
                payment.getPaymentMethod(),
                payment.getTransactionReference(),
                payment.getCreatedAt()
        );
    }

    private String generateReceiptNumber() {
        return "REC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String generateTransactionRef() {
        return "TXN-HD-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }
}
