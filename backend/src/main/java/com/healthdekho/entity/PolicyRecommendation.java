package com.healthdekho.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "policy_recommendations")
public class PolicyRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recommendation_id")
    private Long recommendationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private InsuranceProduct product;

    @Column(name = "customer_goal", length = 500)
    private String customerGoal;

    @Column(name = "customer_age", nullable = false)
    private Integer customerAge;

    @Column(name = "preferred_term_years")
    private Integer preferredTermYears;

    @Column(name = "preferred_policy_type", length = 50)
    private String preferredPolicyType;

    @Column(name = "rank_order")
    private Integer rankOrder;

    @Column(name = "recommendation_reason", nullable = false, columnDefinition = "TEXT")
    private String recommendationReason;

    @Column(name = "suitability_description", columnDefinition = "TEXT")
    private String suitabilityDescription;

    @Column(name = "ai_model", length = 100)
    private String aiModel;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getRecommendationId() {
        return recommendationId;
    }

    public void setRecommendationId(Long recommendationId) {
        this.recommendationId = recommendationId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public InsuranceProduct getProduct() {
        return product;
    }

    public void setProduct(InsuranceProduct product) {
        this.product = product;
    }

    public String getCustomerGoal() {
        return customerGoal;
    }

    public void setCustomerGoal(String customerGoal) {
        this.customerGoal = customerGoal;
    }

    public Integer getCustomerAge() {
        return customerAge;
    }

    public void setCustomerAge(Integer customerAge) {
        this.customerAge = customerAge;
    }

    public Integer getPreferredTermYears() {
        return preferredTermYears;
    }

    public void setPreferredTermYears(Integer preferredTermYears) {
        this.preferredTermYears = preferredTermYears;
    }

    public String getPreferredPolicyType() {
        return preferredPolicyType;
    }

    public void setPreferredPolicyType(String preferredPolicyType) {
        this.preferredPolicyType = preferredPolicyType;
    }

    public Integer getRankOrder() {
        return rankOrder;
    }

    public void setRankOrder(Integer rankOrder) {
        this.rankOrder = rankOrder;
    }

    public String getRecommendationReason() {
        return recommendationReason;
    }

    public void setRecommendationReason(String recommendationReason) {
        this.recommendationReason = recommendationReason;
    }

    public String getSuitabilityDescription() {
        return suitabilityDescription;
    }

    public void setSuitabilityDescription(String suitabilityDescription) {
        this.suitabilityDescription = suitabilityDescription;
    }

    public String getAiModel() {
        return aiModel;
    }

    public void setAiModel(String aiModel) {
        this.aiModel = aiModel;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
