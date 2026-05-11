package com.retailer.rewards.integration;

import com.retailer.rewards.dto.RewardsSummary;
import com.retailer.rewards.model.Transaction;
import com.retailer.rewards.repository.TransactionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("Rewards API Integration Tests")
class RewardsIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private TransactionRepository transactionRepository;

    private String baseUrl;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port + "/api/rewards";
        transactionRepository.deleteAll();
        seedTestData();
    }

    @AfterEach
    void tearDown() {
        transactionRepository.deleteAll();
    }

    @Nested
    @DisplayName("GET /api/rewards")
    class GetAllRewardsIT {

        @Test
        @DisplayName("Returns HTTP 200 with rewards for all seeded customers")
        void allCustomers_returnsSummaries() {
            ResponseEntity<List<RewardsSummary>> response = restTemplate.exchange(
                    baseUrl,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {}
            );

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody()).hasSize(3); // CUST001, CUST002, CUST003
        }

        @Test
        @DisplayName("Each summary contains non-null monthly points map")
        void allCustomers_haveMonthlyPointsMap() {
            ResponseEntity<List<RewardsSummary>> response = restTemplate.exchange(
                    baseUrl,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {}
            );

            assertThat(response.getBody()).isNotNull();
            response.getBody().forEach(summary -> {
                assertThat(summary.getMonthlyPoints()).isNotNull();
                assertThat(summary.getTotalPoints()).isGreaterThanOrEqualTo(0L);
            });
        }
    }

    @Nested
    @DisplayName("GET /api/rewards/{customerId}")
    class GetRewardsByCustomerIT {

        @Test
        @DisplayName("Returns correct rewards for CUST001")
        void cust001_returnsCorrectRewards() {
            ResponseEntity<RewardsSummary> response =
                    restTemplate.getForEntity(baseUrl + "/CUST001", RewardsSummary.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            RewardsSummary summary = response.getBody();
            assertThat(summary).isNotNull();
            assertThat(summary.getCustomerId()).isEqualTo("CUST001");
            assertThat(summary.getCustomerName()).isEqualTo("TestUser1");
            // $120 = 90 pts + $200 = 250 pts + $75 = 25 pts = 365 total
            assertThat(summary.getTotalPoints()).isEqualTo(365L);
        }

        @Test
        @DisplayName("Returns HTTP 404 for non-existent customer")
        void unknownCustomer_returns404() {
            ResponseEntity<String> response =
                    restTemplate.getForEntity(baseUrl + "/NONEXISTENT", String.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Monthly points map keys use YYYY-MMMM format (no hard-coded months)")
        void monthlyPointsKeys_useDynamicFormat() {
            ResponseEntity<RewardsSummary> response =
                    restTemplate.getForEntity(baseUrl + "/CUST001", RewardsSummary.class);

            assertThat(response.getBody()).isNotNull();
            response.getBody().getMonthlyPoints().keySet().forEach(key ->
                    assertThat(key).matches("\\d{4}-[A-Z]+")
            );
        }

        @Test
        @DisplayName("Customer with only sub-threshold transactions earns 0 total points")
        void subThresholdOnly_returnsZeroPoints() {
            // CUST003 has only $30 and $45 transactions seeded
            ResponseEntity<RewardsSummary> response =
                    restTemplate.getForEntity(baseUrl + "/CUST003", RewardsSummary.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getTotalPoints()).isEqualTo(0L);
        }
    }

    @Nested
    @DisplayName("GET /api/rewards/calculate")
    class CalculatePointsIT {

        @Test
        @DisplayName("$120 returns 90 points (spec example)")
        void specExample_returns90() {
            ResponseEntity<Long> response =
                    restTemplate.getForEntity(baseUrl + "/calculate?amount=120", Long.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isEqualTo(90L);
        }

        @Test
        @DisplayName("$0 returns 0 points")
        void zeroDollars_returns0() {
            ResponseEntity<Long> response =
                    restTemplate.getForEntity(baseUrl + "/calculate?amount=0", Long.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isEqualTo(0L);
        }

        @Test
        @DisplayName("Negative amount returns HTTP 400")
        void negativeAmount_returns400() {
            ResponseEntity<String> response =
                    restTemplate.getForEntity(baseUrl + "/calculate?amount=-50", String.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }

        @Test
        @DisplayName("Non-numeric amount returns HTTP 400")
        void nonNumeric_returns400() {
            ResponseEntity<String> response =
                    restTemplate.getForEntity(baseUrl + "/calculate?amount=xyz", String.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }

    private void seedTestData() {
        LocalDate today = LocalDate.now();
        LocalDate m1 = today.minusMonths(2).withDayOfMonth(5);
        LocalDate m2 = today.minusMonths(1).withDayOfMonth(5);
        LocalDate m3 = today.withDayOfMonth(5);

        List<Transaction> transactions = List.of(
                // CUST001 — TestUser1
                // $120 = 90 pts | $200 = 250 pts | $75 = 25 pts  → total 365
                buildTx("CUST001", "TestUser1", m1, new BigDecimal("120.00")),
                buildTx("CUST001", "TestUser1", m2, new BigDecimal("200.00")),
                buildTx("CUST001", "TestUser1", m3, new BigDecimal("75.00")),

                // CUST002 — TestUser2
                // $110 = 70 pts | $50 = 0 pts | $150 = 150 pts → total 220
                buildTx("CUST002", "TestUser2", m1, new BigDecimal("110.00")),
                buildTx("CUST002", "TestUser2", m2, new BigDecimal("50.00")),
                buildTx("CUST002", "TestUser2", m3, new BigDecimal("150.00")),

                // CUST003 — TestUser2 (all sub-threshold) → total 0
                buildTx("CUST003", "TestUser3", m1, new BigDecimal("30.00")),
                buildTx("CUST003", "TestUser3", m2, new BigDecimal("45.00"))
        );

        transactionRepository.saveAll(transactions);
    }


    private Transaction buildTx(String customerId, String customerName,
                                  LocalDate date, BigDecimal amount) {
        return Transaction.builder()
                .customerId(customerId)
                .customerName(customerName)
                .transactionDate(date)
                .amount(amount)
                .build();
    }
}
