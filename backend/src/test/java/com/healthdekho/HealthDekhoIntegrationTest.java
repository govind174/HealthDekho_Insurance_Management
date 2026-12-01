package com.healthdekho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthdekho.dto.auth.LoginRequest;
import com.healthdekho.dto.auth.RegisterRequest;
import com.healthdekho.dto.payment.PremiumPaymentRequest;
import com.healthdekho.dto.policy.PolicyRegistrationRequest;
import com.healthdekho.dto.recommendation.RecommendationRequest;
import com.healthdekho.entity.*;
import com.healthdekho.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HealthDekhoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private InsuranceProductRepository productRepository;

    @Autowired
    private CustomerPolicyRepository policyRepository;

    @Autowired
    private PremiumInstallmentRepository installmentRepository;

    @Autowired
    private PremiumPaymentRepository paymentRepository;

    @Autowired
    private PolicyRecommendationRepository recommendationRepository;

    @MockitoBean
    private ChatClient chatClient;

    private Customer rahul;
    private Customer priya;
    private InsuranceProduct health001;
    private InsuranceProduct life001;
    private InsuranceProduct inactiveProd;
    private InsuranceProduct seniorRestrictedProd;
    private CustomerPolicy rahulPolicy;
    private CustomerPolicy priyaPolicy;

    @BeforeEach
    void setUp() {
        recommendationRepository.deleteAll();
        paymentRepository.deleteAll();
        installmentRepository.deleteAll();
        policyRepository.deleteAll();
        productRepository.deleteAll();
        customerRepository.deleteAll();

        rahul = new Customer();
        rahul.setCustomerName("Rahul Sharma");
        rahul.setDateOfBirth(LocalDate.of(1990, 5, 15));
        rahul.setEmail("rahul@gmail.com");
        rahul.setPhoneNumber("9876543210");
        rahul.setAddress("Delhi");
        rahul.setStatus(CustomerStatus.ACTIVE);
        rahul = customerRepository.save(rahul);

        priya = new Customer();
        priya.setCustomerName("Priya Verma");
        priya.setDateOfBirth(LocalDate.of(1985, 8, 20));
        priya.setEmail("priya@gmail.com");
        priya.setPhoneNumber("9876543211");
        priya.setAddress("Noida");
        priya.setStatus(CustomerStatus.ACTIVE);
        priya = customerRepository.save(priya);

        health001 = createProduct("HEALTH001", "Health Plus Plan", "HEALTH", 5, "500000.00", PremiumFrequency.MONTHLY, "1200.00", 18, 65, true);
        life001 = createProduct("LIFE001", "Secure Life Plan", "LIFE", 10, "1000000.00", PremiumFrequency.YEARLY, "10200.00", 18, 60, true);
        inactiveProd = createProduct("OLD001", "Legacy Plan", "LIFE", 5, "300000.00", PremiumFrequency.YEARLY, "5000.00", 18, 65, false);
        seniorRestrictedProd = createProduct("SENIOR001", "Senior Care Plan", "HEALTH", 5, "500000.00", PremiumFrequency.YEARLY, "9000.00", 60, 80, true);

        rahulPolicy = createPolicyWithInstallments(rahul, health001, "HDK-2026-1001", LocalDate.now().minusMonths(2));
        priyaPolicy = createPolicyWithInstallments(priya, life001, "HDK-2026-1002", LocalDate.now().minusMonths(1));
    }

    private InsuranceProduct createProduct(String code, String name, String type, int term, String sum,
                                           PremiumFrequency freq, String premium, int minAge, int maxAge, boolean active) {
        InsuranceProduct p = new InsuranceProduct();
        p.setProductCode(code);
        p.setPolicyName(name);
        p.setPolicyType(type);
        p.setPolicyTermYears(term);
        p.setSumInsured(new BigDecimal(sum));
        p.setPremiumFrequency(freq);
        p.setPremiumAmount(new BigDecimal(premium));
        p.setMinEntryAge(minAge);
        p.setMaxEntryAge(maxAge);
        p.setActive(active);
        return productRepository.save(p);
    }

    private CustomerPolicy createPolicyWithInstallments(Customer customer, InsuranceProduct product, String policyNo, LocalDate startDate) {
        int count = product.getPolicyTermYears() * product.getPremiumFrequency().periodsPerYear();
        CustomerPolicy policy = new CustomerPolicy();
        policy.setPolicyNumber(policyNo);
        policy.setCustomer(customer);
        policy.setProduct(product);
        policy.setPolicyStartDate(startDate);
        policy.setPolicyMaturityDate(startDate.plusYears(product.getPolicyTermYears()));
        policy.setPolicyTermYears(product.getPolicyTermYears());
        policy.setPremiumFrequency(product.getPremiumFrequency());
        policy.setPremiumAmount(product.getPremiumAmount());
        policy.setSumInsured(product.getSumInsured());
        policy.setTotalPremiumPayable(product.getPremiumAmount().multiply(BigDecimal.valueOf(count)));
        policy.setPolicyStatus(PolicyStatus.ACTIVE);
        policy = policyRepository.save(policy);

        for (int i = 1; i <= 3; i++) {
            LocalDate due = product.getPremiumFrequency().dueDateForInstallment(startDate, i);
            PremiumInstallment inst = new PremiumInstallment();
            inst.setPolicy(policy);
            inst.setInstallmentNumber(i);
            inst.setDueDate(due);
            inst.setGracePeriodEndDate(due.plusMonths(1));
            inst.setPremiumAmount(product.getPremiumAmount());
            inst.setPenaltyAmount(BigDecimal.ZERO);
            inst.setAmountPaid(BigDecimal.ZERO);
            inst.setPaymentStatus(LocalDate.now().isAfter(inst.getGracePeriodEndDate()) ? PaymentStatus.OVERDUE : PaymentStatus.PENDING);
            installmentRepository.save(inst);
        }
        return policy;
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void authenticationAndCrossCustomerIsolationWork() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("rahul@gmail.com", "WrongPassword"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));

        String rahulToken = loginAndGetToken("rahul@gmail.com", "Password@123");

        // Rahul cannot view Priya's policy payment details
        mockMvc.perform(get("/api/payments/policy/HDK-2026-1002")
                        .header("Authorization", "Bearer " + rahulToken))
                .andExpect(status().isNotFound());

        // Rahul's search for Priya's policy returns empty
        mockMvc.perform(get("/api/policies/search")
                        .param("policyNumber", "HDK-2026-1002")
                        .header("Authorization", "Bearer " + rahulToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void dashboardAndAvailableProductsRespectOwnershipAndActiveStatus() throws Exception {
        String rahulToken = loginAndGetToken("rahul@gmail.com", "Password@123");

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + rahulToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPolicies").value(1))
                .andExpect(jsonPath("$.policies[0].policyNumber").value("HDK-2026-1001"));

        // Available products exclude HEALTH001 (registered) and OLD001 (inactive)
        MvcResult availRes = mockMvc.perform(get("/api/products/available")
                        .header("Authorization", "Bearer " + rahulToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode arr = objectMapper.readTree(availRes.getResponse().getContentAsString());
        List<String> codes = new java.util.ArrayList<>();
        arr.forEach(n -> codes.add(n.get("productCode").asText()));
        assertThat(codes).contains("LIFE001").doesNotContain("HEALTH001", "OLD001");
    }

    @Test
    void policyRegistrationEnforcesRulesAndCreatesInstallments() throws Exception {
        String rahulToken = loginAndGetToken("rahul@gmail.com", "Password@123");

        // Duplicate product registration rejected with 409
        mockMvc.perform(post("/api/policies/register")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PolicyRegistrationRequest("HEALTH001", LocalDate.now()))))
                .andExpect(status().isConflict());

        // Age-ineligible product rejected with 400 (Rahul is ~36, SENIOR001 min age is 60)
        mockMvc.perform(post("/api/policies/register")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PolicyRegistrationRequest("SENIOR001", LocalDate.now()))))
                .andExpect(status().isBadRequest());

        // Valid registration succeeds and generates 10 yearly installments
        MvcResult regRes = mockMvc.perform(post("/api/policies/register")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PolicyRegistrationRequest("LIFE001", LocalDate.now()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productCode").value("LIFE001"))
                .andReturn();

        long policyId = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("policyId").asLong();
        assertThat(installmentRepository.findByPolicyPolicyIdOrderByInstallmentNumberAsc(policyId)).hasSize(10);
    }

    @Test
    void premiumPaymentSupportsPartialPenaltyAndDuplicatePrevention() throws Exception {
        String rahulToken = loginAndGetToken("rahul@gmail.com", "Password@123");

        List<PremiumInstallment> installments = installmentRepository.findByPolicyPolicyIdOrderByInstallmentNumberAsc(rahulPolicy.getPolicyId());
        PremiumInstallment overdueInst = installments.get(0); // due 2 months ago, grace ended 1 month ago -> 10% penalty applies (1200 + 120 = 1320)
        PremiumInstallment currentInst = installments.get(2); // due today -> no penalty (1200)

        // Partial payment on current installment
        mockMvc.perform(post("/api/payments/pay")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PremiumPaymentRequest(
                                "HDK-2026-1001",
                                List.of(currentInst.getInstallmentId()),
                                new BigDecimal("500.00"),
                                "UPI",
                                "TXN-TEST-PARTIAL-1"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.policyFullyPaid").value(false));

        // Duplicate transaction reference rejected with 409
        mockMvc.perform(post("/api/payments/pay")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PremiumPaymentRequest(
                                "HDK-2026-1001",
                                List.of(currentInst.getInstallmentId()),
                                new BigDecimal("100.00"),
                                "UPI",
                                "TXN-TEST-PARTIAL-1"
                        ))))
                .andExpect(status().isConflict());

        // Overpayment rejected with 400
        mockMvc.perform(post("/api/payments/pay")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PremiumPaymentRequest(
                                "HDK-2026-1001",
                                List.of(currentInst.getInstallmentId()),
                                new BigDecimal("900.00"),
                                "CARD",
                                "TXN-TEST-OVER-1"
                        ))))
                .andExpect(status().isBadRequest());

        // Late payment after grace period applies 10% penalty (1200 + 120 = 1320)
        mockMvc.perform(post("/api/payments/pay")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PremiumPaymentRequest(
                                "HDK-2026-1001",
                                List.of(overdueInst.getInstallmentId()),
                                new BigDecimal("1320.00"),
                                "NET_BANKING",
                                "TXN-TEST-LATE-1"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPenaltyPaid").value(120.00));
    }

    @Test
    void policySearchValidatesCriteriaAndReturnsPagedResults() throws Exception {
        String rahulToken = loginAndGetToken("rahul@gmail.com", "Password@123");

        // Blank search rejected with 400
        mockMvc.perform(get("/api/policies/search")
                        .header("Authorization", "Bearer " + rahulToken))
                .andExpect(status().isBadRequest());

        // Matching policyNumber + matching DOB returns 1
        mockMvc.perform(get("/api/policies/search")
                        .param("policyNumber", "HDK-2026-1001")
                        .param("dateOfBirth", "1990-05-15")
                        .header("Authorization", "Bearer " + rahulToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Matching policyNumber + wrong DOB returns 0
        mockMvc.perform(get("/api/policies/search")
                        .param("policyNumber", "HDK-2026-1001")
                        .param("dateOfBirth", "1999-01-01")
                        .header("Authorization", "Bearer " + rahulToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void aiRecommendationsFilterHallucinationsAndHandleFailuresCleanly() throws Exception {
        String rahulToken = loginAndGetToken("rahul@gmail.com", "Password@123");

        ChatClient.ChatClientRequestSpec reqSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec callSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(reqSpec);
        when(reqSpec.system(anyString())).thenReturn(reqSpec);
        when(reqSpec.user(anyString())).thenReturn(reqSpec);
        when(reqSpec.call()).thenReturn(callSpec);

        // AI returns 1 valid eligible product (LIFE001), 1 already-registered (HEALTH001), and 1 hallucinated (FAKE999)
        when(callSpec.content()).thenReturn("""
                [
                  {"productCode": "HEALTH001", "rankOrder": 1, "recommendationReason": "Already owned", "suitabilityDescription": "High"},
                  {"productCode": "LIFE001", "rankOrder": 2, "recommendationReason": "Long-term financial protection for family", "suitabilityDescription": "High Match"},
                  {"productCode": "FAKE999", "rankOrder": 3, "recommendationReason": "Hallucinated plan", "suitabilityDescription": "High"}
                ]
                """);

        mockMvc.perform(post("/api/recommendations/generate")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecommendationRequest(
                                null, "Family financial protection", 10, "LIFE", null
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations.length()").value(1))
                .andExpect(jsonPath("$.recommendations[0].productCode").value("LIFE001"));

        // AI failure returns 503 with zero fabricated recommendations
        when(callSpec.content()).thenThrow(new RuntimeException("Bedrock timeout"));
        mockMvc.perform(post("/api/recommendations/generate")
                        .header("Authorization", "Bearer " + rahulToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecommendationRequest(
                                null, "Family financial protection", 10, "LIFE", null
                        ))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_SERVICE_UNAVAILABLE"));
    }

    @Test
    void newCustomerRegistrationStartsWithEmptyDashboard() throws Exception {
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(
                                "Anita Desai",
                                LocalDate.of(1994, 4, 10),
                                "anita@gmail.com",
                                "Password@123",
                                "9876500001",
                                "Mumbai"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPolicies").value(0))
                .andExpect(jsonPath("$.policies").isEmpty());
    }
}
