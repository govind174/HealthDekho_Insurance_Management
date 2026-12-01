package com.healthdekho.repository;

import com.healthdekho.entity.PolicyRecommendation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PolicyRecommendationRepository extends JpaRepository<PolicyRecommendation, Long> {

    @EntityGraph(attributePaths = {"product"})
    List<PolicyRecommendation> findByCustomerCustomerIdOrderByCreatedAtDescRecommendationIdAsc(Long customerId);
}
