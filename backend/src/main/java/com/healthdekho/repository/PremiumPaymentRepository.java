package com.healthdekho.repository;

import com.healthdekho.entity.PremiumPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PremiumPaymentRepository extends JpaRepository<PremiumPayment, Long> {

    boolean existsByTransactionReferenceIgnoreCase(String transactionReference);

    @Query("""
        SELECT pp FROM PremiumPayment pp
        JOIN FETCH pp.installment pi
        WHERE pi.policy.policyId = :policyId
        ORDER BY pp.paymentDate DESC, pp.paymentId DESC
        """)
    List<PremiumPayment> findByPolicyIdOrderByDateDesc(@Param("policyId") Long policyId);
}
