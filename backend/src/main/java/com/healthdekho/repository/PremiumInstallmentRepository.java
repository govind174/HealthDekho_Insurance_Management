package com.healthdekho.repository;

import com.healthdekho.entity.PremiumInstallment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PremiumInstallmentRepository extends JpaRepository<PremiumInstallment, Long> {

    List<PremiumInstallment> findByPolicyPolicyIdOrderByInstallmentNumberAsc(Long policyId);

    List<PremiumInstallment> findByPolicyPolicyIdIn(List<Long> policyIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT pi FROM PremiumInstallment pi
        WHERE pi.policy.policyId = :policyId
          AND pi.installmentId IN :installmentIds
        ORDER BY pi.installmentNumber ASC
        """)
    List<PremiumInstallment> findByPolicyIdAndIdsForUpdate(
            @Param("policyId") Long policyId,
            @Param("installmentIds") List<Long> installmentIds);
}
