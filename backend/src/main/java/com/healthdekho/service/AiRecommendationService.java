package com.healthdekho.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthdekho.dto.recommendation.RecommendationItemDto;
import com.healthdekho.dto.recommendation.RecommendationRequest;
import com.healthdekho.dto.recommendation.RecommendationResponse;
import com.healthdekho.entity.Customer;
import com.healthdekho.entity.InsuranceProduct;
import com.healthdekho.entity.PolicyRecommendation;
import com.healthdekho.exception.AiServiceUnavailableException;
import com.healthdekho.exception.BusinessValidationException;
import com.healthdekho.repository.CustomerPolicyRepository;
import com.healthdekho.repository.InsuranceProductRepository;
import com.healthdekho.repository.PolicyRecommendationRepository;
import com.healthdekho.security.AuthenticatedCustomerProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.bedrock.converse.BedrockProxyChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AiRecommendationService {

    private static final Logger log = LoggerFactory.getLogger(AiRecommendationService.class);

    private final ObjectProvider<ChatClient> chatClientProvider;
    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
    private final ObjectProvider<BedrockProxyChatModel> bedrockChatModelProvider;
    private final InsuranceProductRepository productRepository;
    private final CustomerPolicyRepository customerPolicyRepository;
    private final PolicyRecommendationRepository recommendationRepository;
    private final AuthenticatedCustomerProvider authenticatedCustomerProvider;
    private final ObjectMapper objectMapper;

    @Value("${spring.ai.bedrock.converse.chat.options.model:amazon.nova-lite-v1:0}")
    private String configuredModelId;

    public AiRecommendationService(
            ObjectProvider<ChatClient> chatClientProvider,
            ObjectProvider<ChatClient.Builder> chatClientBuilderProvider,
            ObjectProvider<BedrockProxyChatModel> bedrockChatModelProvider,
            InsuranceProductRepository productRepository,
            CustomerPolicyRepository customerPolicyRepository,
            PolicyRecommendationRepository recommendationRepository,
            AuthenticatedCustomerProvider authenticatedCustomerProvider,
            ObjectMapper objectMapper
    ) {
        this.chatClientProvider = chatClientProvider;
        this.chatClientBuilderProvider = chatClientBuilderProvider;
        this.bedrockChatModelProvider = bedrockChatModelProvider;
        this.productRepository = productRepository;
        this.customerPolicyRepository = customerPolicyRepository;
        this.recommendationRepository = recommendationRepository;
        this.authenticatedCustomerProvider = authenticatedCustomerProvider;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RecommendationResponse generateRecommendations(RecommendationRequest request) {
        Customer customer = authenticatedCustomerProvider.getCurrentCustomer();
        LocalDate effectiveDob = request.dateOfBirth() != null ? request.dateOfBirth() : customer.getDateOfBirth();
        LocalDate today = LocalDate.now();
        if (effectiveDob.isAfter(today)) {
            throw new BusinessValidationException("INVALID_DOB", "Date of birth cannot be in the future.");
        }

        int calculatedAge = Period.between(effectiveDob, today).getYears();

        Set<Long> registeredProductIds = customerPolicyRepository
                .findByCustomerCustomerIdOrderByCreatedAtDesc(customer.getCustomerId())
                .stream()
                .map(cp -> cp.getProduct().getProductId())
                .collect(Collectors.toSet());

        List<InsuranceProduct> eligibleProducts = productRepository.findByActiveTrueOrderByProductIdAsc()
                .stream()
                .filter(product -> !registeredProductIds.contains(product.getProductId()))
                .filter(product -> isAgeEligible(product, calculatedAge))
                .toList();

        if (eligibleProducts.isEmpty()) {
            return new RecommendationResponse(
                    calculatedAge,
                    request.insuranceGoal().trim(),
                    "Spring AI - AWS Bedrock (" + configuredModelId + ")",
                    List.of()
            );
        }

        Map<String, InsuranceProduct> eligibleByCode = eligibleProducts.stream()
                .collect(Collectors.toMap(
                        p -> p.getProductCode().toUpperCase(Locale.ROOT),
                        Function.identity()
                ));

        ChatClient chatClient = resolveChatClient();
        if (chatClient == null) {
            throw new AiServiceUnavailableException(
                    "AI recommendation service is not available. Please configure AWS Bedrock credentials and try again.");
        }

        String catalogJson = buildCatalogJson(eligibleProducts);
        String promptText = buildPrompt(calculatedAge, request, catalogJson);

        String rawResponse;
        try {
            rawResponse = chatClient.prompt()
                    .system("""
                            You are an insurance product recommendation assistant for HealthDekho.
                            You MUST ONLY recommend products from the supplied eligible catalog JSON.
                            Never invent product codes, prices, terms, or coverage amounts.
                            Respond ONLY with a valid JSON array of objects containing:
                            productCode, rankOrder, recommendationReason, suitabilityDescription.
                            """)
                    .user(promptText)
                    .call()
                    .content();
        } catch (Exception ex) {
            log.warn("AWS Bedrock recommendation call failed: {}", ex.getMessage());
            throw new AiServiceUnavailableException(
                    "Unable to fetch AI recommendations from AWS Bedrock right now. Please try again later or browse available products directly.",
                    ex
            );
        }

        List<AiModelRecommendationItem> parsedItems = parseAiResponse(rawResponse);

        // Strictly validate returned product codes against active, unregistered, eligible DB products
        List<PolicyRecommendation> toPersist = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();
        String modelLabel = "Spring AI - Bedrock (" + configuredModelId + ")";

        int fallbackRank = 1;
        for (AiModelRecommendationItem item : parsedItems) {
            if (item == null || item.productCode() == null || item.productCode().isBlank()) {
                continue;
            }
            String normalizedCode = item.productCode().trim().toUpperCase(Locale.ROOT);
            InsuranceProduct matchedProduct = eligibleByCode.get(normalizedCode);
            if (matchedProduct == null || !seenCodes.add(normalizedCode)) {
                log.warn("Rejected AI recommendation with invalid/ineligible/duplicate productCode={}", item.productCode());
                continue;
            }

            String reason = item.recommendationReason() != null && !item.recommendationReason().isBlank()
                    ? item.recommendationReason().trim()
                    : "Aligned with your stated insurance goals and age eligibility.";
            String suitability = item.suitabilityDescription() != null && !item.suitabilityDescription().isBlank()
                    ? item.suitabilityDescription().trim()
                    : "Suitable for your profile and preferences.";

            PolicyRecommendation entity = new PolicyRecommendation();
            entity.setCustomer(customer);
            entity.setProduct(matchedProduct);
            entity.setCustomerGoal(request.insuranceGoal().trim());
            entity.setCustomerAge(calculatedAge);
            entity.setPreferredTermYears(request.preferredTermYears());
            entity.setPreferredPolicyType(request.preferredPolicyType() != null ? request.preferredPolicyType().trim() : null);
            entity.setRankOrder(item.rankOrder() != null ? item.rankOrder() : fallbackRank);
            entity.setRecommendationReason(reason);
            entity.setSuitabilityDescription(suitability);
            entity.setAiModel(modelLabel);
            toPersist.add(entity);
            fallbackRank++;
        }

        if (toPersist.isEmpty()) {
            throw new AiServiceUnavailableException(
                    "AI service returned no valid product recommendations matching eligible catalog products. Please try again.");
        }

        List<PolicyRecommendation> saved = recommendationRepository.saveAll(toPersist);
        List<RecommendationItemDto> itemDtos = saved.stream()
                .sorted(Comparator.comparing(PolicyRecommendation::getRankOrder, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(AiRecommendationService::toDto)
                .toList();

        return new RecommendationResponse(
                calculatedAge,
                request.insuranceGoal().trim(),
                modelLabel,
                itemDtos
        );
    }

    @Transactional(readOnly = true)
    public List<RecommendationItemDto> getRecommendationHistory() {
        Long customerId = authenticatedCustomerProvider.getCurrentCustomerId();
        return recommendationRepository
                .findByCustomerCustomerIdOrderByCreatedAtDescRecommendationIdAsc(customerId)
                .stream()
                .map(AiRecommendationService::toDto)
                .toList();
    }

    private ChatClient resolveChatClient() {
        ChatClient client = chatClientProvider.getIfAvailable();
        if (client != null) {
            return client;
        }
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder != null) {
            return builder.build();
        }
        BedrockProxyChatModel model = bedrockChatModelProvider.getIfAvailable();
        return model != null ? ChatClient.builder(model).build() : null;
    }

    private boolean isAgeEligible(InsuranceProduct product, int age) {
        int minAge = product.getMinEntryAge() != null ? product.getMinEntryAge() : 18;
        int maxAge = product.getMaxEntryAge() != null ? product.getMaxEntryAge() : 65;
        return age >= minAge && age <= maxAge;
    }

    private String buildCatalogJson(List<InsuranceProduct> products) {
        try {
            List<Map<String, Object>> catalog = products.stream()
                    .map(p -> Map.<String, Object>of(
                            "productCode", p.getProductCode(),
                            "policyName", p.getPolicyName(),
                            "policyType", p.getPolicyType(),
                            "policyTermYears", p.getPolicyTermYears(),
                            "sumInsured", p.getSumInsured(),
                            "premiumFrequency", p.getPremiumFrequency().name(),
                            "premiumAmount", p.getPremiumAmount(),
                            "minEntryAge", p.getMinEntryAge() != null ? p.getMinEntryAge() : 18,
                            "maxEntryAge", p.getMaxEntryAge() != null ? p.getMaxEntryAge() : 65
                    ))
                    .toList();
            return objectMapper.writeValueAsString(catalog);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize eligible product catalog.", ex);
        }
    }

    private String buildPrompt(int age, RecommendationRequest request, String catalogJson) {
        return String.format("""
                Customer Profile & Preferences:
                - Calculated Age: %d years
                - Insurance Goal: %s
                - Preferred Policy Term (Years): %s
                - Preferred Policy Type: %s
                - Additional Preferences: %s

                Eligible Unregistered Insurance Products (from PostgreSQL database):
                %s

                Task:
                Rank up to 3 most suitable products from the Eligible Unregistered Insurance Products list above.
                Return ONLY a JSON array (no markdown prose outside JSON) with objects:
                [
                  {
                    "productCode": "exact productCode from catalog",
                    "rankOrder": 1,
                    "recommendationReason": "clear 1-2 sentence explanation tailored to age and goal",
                    "suitabilityDescription": "e.g. High Match - concise suitability explanation"
                  }
                ]
                """,
                age,
                request.insuranceGoal().trim(),
                request.preferredTermYears() != null ? request.preferredTermYears() + " years" : "Any",
                request.preferredPolicyType() != null && !request.preferredPolicyType().isBlank() ? request.preferredPolicyType().trim() : "Any",
                request.additionalPreferences() != null && !request.additionalPreferences().isBlank() ? request.additionalPreferences().trim() : "None",
                catalogJson
        );
    }

    private List<AiModelRecommendationItem> parseAiResponse(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new AiServiceUnavailableException("AI service returned an empty response.");
        }
        String cleaned = rawResponse.trim();
        if (cleaned.startsWith("```")) {
            int firstNewline = cleaned.indexOf('\n');
            int lastFence = cleaned.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                cleaned = cleaned.substring(firstNewline + 1, lastFence).trim();
            }
        }
        int arrayStart = cleaned.indexOf('[');
        int arrayEnd = cleaned.lastIndexOf(']');
        if (arrayStart >= 0 && arrayEnd > arrayStart) {
            cleaned = cleaned.substring(arrayStart, arrayEnd + 1);
        }

        try {
            return objectMapper.readValue(cleaned, new TypeReference<>() {});
        } catch (Exception ex) {
            log.warn("Failed to parse AI recommendation JSON response: {}", ex.getMessage());
            throw new AiServiceUnavailableException("AI service returned an unreadable response format. Please try again.");
        }
    }

    public static RecommendationItemDto toDto(PolicyRecommendation rec) {
        InsuranceProduct product = rec.getProduct();
        return new RecommendationItemDto(
                rec.getRecommendationId(),
                product.getProductCode(),
                product.getPolicyName(),
                product.getPolicyType(),
                product.getPolicyTermYears(),
                product.getSumInsured(),
                product.getPremiumFrequency(),
                product.getPremiumAmount(),
                rec.getRecommendationReason(),
                rec.getSuitabilityDescription(),
                rec.getAiModel(),
                rec.getRankOrder(),
                rec.getCreatedAt()
        );
    }

    public record AiModelRecommendationItem(
            String productCode,
            Integer rankOrder,
            String recommendationReason,
            String suitabilityDescription
    ) {
    }
}
