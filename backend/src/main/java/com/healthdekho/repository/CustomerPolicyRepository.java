package com.healthdekho.repository;

import com.healthdekho.entity.CustomerPolicy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CustomerPolicyRepository extends JpaRepository<CustomerPolicy, Long> {

    @EntityGraph(attributePaths = {"product", "customer"})
    List<CustomerPolicy> findByCustomerCustomerIdOrderByCreatedAtDesc(Long customerId);

    boolean existsByCustomerCustomerIdAndProductProductId(Long customerId, Long productId);

    @EntityGraph(attributePaths = {"product", "customer"})
    Optional<CustomerPolicy> findByPolicyNumberIgnoreCaseAndCustomerCustomerId(String policyNumber, Long customerId);

    @EntityGraph(attributePaths = {"product", "customer"})
    @Query("""
        SELECT cp FROM CustomerPolicy cp
        JOIN cp.customer c
        JOIN cp.product p
        WHERE c.customerId = :customerId
          AND LOWER(cp.policyNumber) = LOWER(:policyNumber)
        """)
    Page<CustomerPolicy> searchByCustomerAndExactPolicyNumber(
            @Param("customerId") Long customerId,
            @Param("policyNumber") String policyNumber,
            Pageable pageable);

    @EntityGraph(attributePaths = {"product", "customer"})
    @Query("""
        SELECT cp FROM CustomerPolicy cp
        JOIN cp.customer c
        JOIN cp.product p
        WHERE c.customerId = :customerId
          AND LOWER(cp.policyNumber) = LOWER(:policyNumber)
          AND c.dateOfBirth = :dateOfBirth
        """)
    Page<CustomerPolicy> searchByCustomerAndPolicyNumberAndDob(
            @Param("customerId") Long customerId,
            @Param("policyNumber") String policyNumber,
            @Param("dateOfBirth") LocalDate dateOfBirth,
            Pageable pageable);

    @EntityGraph(attributePaths = {"product", "customer"})
    @Query("""
        SELECT cp FROM CustomerPolicy cp
        JOIN cp.customer c
        JOIN cp.product p
        WHERE c.customerId = :customerId
          AND LOWER(c.customerName) LIKE LOWER(CONCAT('%', :customerName, '%'))
        """)
    Page<CustomerPolicy> searchByCustomerAndCustomerName(
            @Param("customerId") Long customerId,
            @Param("customerName") String customerName,
            Pageable pageable);

    @EntityGraph(attributePaths = {"product", "customer"})
    @Query("""
        SELECT cp FROM CustomerPolicy cp
        JOIN cp.customer c
        JOIN cp.product p
        WHERE c.customerId = :customerId
          AND LOWER(cp.policyNumber) = LOWER(:policyNumber)
          AND LOWER(c.customerName) LIKE LOWER(CONCAT('%', :customerName, '%'))
          AND (:dateOfBirth IS NULL OR c.dateOfBirth = :dateOfBirth)
        """)
    Page<CustomerPolicy> searchByCustomerAndCombinedCriteria(
            @Param("customerId") Long customerId,
            @Param("policyNumber") String policyNumber,
            @Param("customerName") String customerName,
            @Param("dateOfBirth") LocalDate dateOfBirth,
            Pageable pageable);

    @Query(value = "SELECT COALESCE(MAX(policy_id), 0) + 1 FROM customer_policies", nativeQuery = true)
    Long nextSequenceHint();
}
