package com.retailer.rewards.service;

import com.retailer.rewards.dto.RewardsSummary;
import com.retailer.rewards.exception.CustomerNotFoundException;
import com.retailer.rewards.model.Transaction;
import com.retailer.rewards.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RewardsServiceImpl}.
 *
 * <p>All database interactions are mocked via Mockito so that only the pure
 * business logic is exercised here — no Spring context is loaded.
 *
 * @author Rewards Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RewardsServiceImpl Unit Tests")
class RewardsServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private RewardsServiceImpl rewardsService;

    // ─────────────────────────────────────────────────────────────────────────
    // calculatePointsForAmount tests
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("calculatePointsForAmount()")
    class CalculatePointsTests {

        @Test
        @DisplayName("$0 purchase earns 0 points")
        void zeroDollars_earnsZeroPoints() {
            assertThat(rewardsService.calculatePointsForAmount(0)).isEqualTo(0L);
        }

        @Test
        @DisplayName("$30 purchase (below $50 threshold) earns 0 points")
        void belowLowerThreshold_earnsZeroPoints() {
            assertThat(rewardsService.calculatePointsForAmount(30)).isEqualTo(0L);
        }

        @Test
        @DisplayName("Exactly $50 earns 0 points (boundary)")
        void exactlyFiftyDollars_earnsZeroPoints() {
            assertThat(rewardsService.calculatePointsForAmount(50)).isEqualTo(0L);
        }

        @Test
        @DisplayName("$51 earns 1 point (just above lower threshold)")
        void justAboveLowerThreshold_earnsOnePoint() {
            assertThat(rewardsService.calculatePointsForAmount(51)).isEqualTo(1L);
        }

        @Test
        @DisplayName("$75 earns 25 points (in single-point tier)")
        void seventyFiveDollars_earns25Points() {
            // 1 * (75 - 50) = 25
            assertThat(rewardsService.calculatePointsForAmount(75)).isEqualTo(25L);
        }

        @Test
        @DisplayName("Exactly $100 earns 50 points (upper boundary)")
        void exactlyHundredDollars_earns50Points() {
            // 1 * (100 - 50) = 50
            assertThat(rewardsService.calculatePointsForAmount(100)).isEqualTo(50L);
        }

        @Test
        @DisplayName("$101 earns 52 points (just into double-point tier)")
        void justAboveUpperThreshold_earns52Points() {
            // 1 * 50 + 2 * 1 = 52
            assertThat(rewardsService.calculatePointsForAmount(101)).isEqualTo(52L);
        }

        @Test
        @DisplayName("$120 earns 90 points (canonical example from spec)")
        void specExample_120Dollars_earns90Points() {
            // 2 * (120 - 100) + 1 * 50 = 40 + 50 = 90
            assertThat(rewardsService.calculatePointsForAmount(120)).isEqualTo(90L);
        }

        @Test
        @DisplayName("$200 earns 250 points")
        void twoHundredDollars_earns250Points() {
            // 2 * (200 - 100) + 1 * 50 = 200 + 50 = 250
            assertThat(rewardsService.calculatePointsForAmount(200)).isEqualTo(250L);
        }

        @Test
        @DisplayName("$500 earns 850 points")
        void fiveHundredDollars_earns850Points() {
            // 2 * (500 - 100) + 1 * 50 = 800 + 50 = 850
            assertThat(rewardsService.calculatePointsForAmount(500)).isEqualTo(850L);
        }

        @Test
        @DisplayName("Fractional cents are truncated (whole-dollar rule)")
        void fractionalCents_areTruncated() {
            // $120.99 -> treated as $120 -> 90 points
            assertThat(rewardsService.calculatePointsForAmount(120.99)).isEqualTo(90L);
        }

        @Test
        @DisplayName("Negative amount throws IllegalArgumentException")
        void negativeAmount_throwsIllegalArgumentException() {
            assertThatThrownBy(() -> rewardsService.calculatePointsForAmount(-1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("negative");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getRewardsByCustomerId tests
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getRewardsByCustomerId()")
    class GetRewardsByCustomerTests {

        private static final String CUSTOMER_ID = "CUST001";

        @BeforeEach
        void setUp() {
            when(transactionRepository.existsByCustomerId(CUSTOMER_ID)).thenReturn(true);
        }

        @Test
        @DisplayName("Returns correct monthly and total points for single customer")
        void singleCustomer_returnsCorrectSummary() {
            LocalDate baseDate = LocalDate.now().minusMonths(1).withDayOfMonth(10);
            List<Transaction> txList = List.of(
                    buildTransaction(CUSTOMER_ID, "Alice", baseDate, new BigDecimal("120.00")),
                    buildTransaction(CUSTOMER_ID, "Alice", baseDate.plusDays(5), new BigDecimal("75.00"))
            );

            when(transactionRepository
                    .findByCustomerIdAndTransactionDateBetweenOrderByTransactionDateAsc(
                            eq(CUSTOMER_ID), any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(txList);

            RewardsSummary summary = rewardsService.getRewardsByCustomerId(CUSTOMER_ID);

            assertThat(summary.getCustomerId()).isEqualTo(CUSTOMER_ID);
            assertThat(summary.getCustomerName()).isEqualTo("Alice");
            // $120 = 90 pts, $75 = 25 pts → total = 115
            assertThat(summary.getTotalPoints()).isEqualTo(115L);
            assertThat(summary.getMonthlyPoints()).isNotEmpty();
        }

        @Test
        @DisplayName("Returns zero points when all transactions are below $50")
        void allTransactionsBelowThreshold_returnsZeroPoints() {
            LocalDate baseDate = LocalDate.now().withDayOfMonth(5);
            List<Transaction> txList = List.of(
                    buildTransaction(CUSTOMER_ID, "Alice", baseDate, new BigDecimal("30.00")),
                    buildTransaction(CUSTOMER_ID, "Alice", baseDate.plusDays(3), new BigDecimal("49.99"))
            );

            when(transactionRepository
                    .findByCustomerIdAndTransactionDateBetweenOrderByTransactionDateAsc(
                            eq(CUSTOMER_ID), any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(txList);

            RewardsSummary summary = rewardsService.getRewardsByCustomerId(CUSTOMER_ID);
            assertThat(summary.getTotalPoints()).isEqualTo(0L);
        }

        @Test
        @DisplayName("Returns empty monthlyPoints map when no transactions in window")
        void noTransactionsInWindow_returnsEmptyMonthlyMap() {
            when(transactionRepository
                    .findByCustomerIdAndTransactionDateBetweenOrderByTransactionDateAsc(
                            eq(CUSTOMER_ID), any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(Collections.emptyList());

            RewardsSummary summary = rewardsService.getRewardsByCustomerId(CUSTOMER_ID);
            assertThat(summary.getMonthlyPoints()).isEmpty();
            assertThat(summary.getTotalPoints()).isEqualTo(0L);
        }

        @Test
        @DisplayName("Throws CustomerNotFoundException for unknown customer")
        void unknownCustomer_throwsCustomerNotFoundException() {
            when(transactionRepository.existsByCustomerId("UNKNOWN")).thenReturn(false);

            assertThatThrownBy(() -> rewardsService.getRewardsByCustomerId("UNKNOWN"))
                    .isInstanceOf(CustomerNotFoundException.class)
                    .hasMessageContaining("UNKNOWN");
        }

        @Test
        @DisplayName("Throws IllegalArgumentException for blank customer ID")
        void blankCustomerId_throwsIllegalArgumentException() {
            assertThatThrownBy(() -> rewardsService.getRewardsByCustomerId("  "))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Throws IllegalArgumentException for null customer ID")
        void nullCustomerId_throwsIllegalArgumentException() {
            assertThatThrownBy(() -> rewardsService.getRewardsByCustomerId(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Aggregates points correctly across multiple months")
        void multipleMonths_aggregatesCorrectly() {
            LocalDate m1 = LocalDate.now().minusMonths(2).withDayOfMonth(5);
            LocalDate m2 = LocalDate.now().minusMonths(1).withDayOfMonth(5);
            LocalDate m3 = LocalDate.now().withDayOfMonth(5);

            List<Transaction> txList = List.of(
                    buildTransaction(CUSTOMER_ID, "Alice", m1, new BigDecimal("120.00")), // 90 pts
                    buildTransaction(CUSTOMER_ID, "Alice", m2, new BigDecimal("200.00")), // 250 pts
                    buildTransaction(CUSTOMER_ID, "Alice", m3, new BigDecimal("75.00"))   // 25 pts
            );

            when(transactionRepository
                    .findByCustomerIdAndTransactionDateBetweenOrderByTransactionDateAsc(
                            eq(CUSTOMER_ID), any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(txList);

            RewardsSummary summary = rewardsService.getRewardsByCustomerId(CUSTOMER_ID);

            assertThat(summary.getTotalPoints()).isEqualTo(365L); // 90 + 250 + 25
            assertThat(summary.getMonthlyPoints()).hasSize(3);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // getAllCustomerRewards tests
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAllCustomerRewards()")
    class GetAllCustomerRewardsTests {

        @Test
        @DisplayName("Returns one summary per distinct customer")
        void multipleCustomers_returnsOneSummaryEach() {
            LocalDate baseDate = LocalDate.now().withDayOfMonth(5);

            List<Transaction> txList = List.of(
                    buildTransaction("CUST001", "Alice", baseDate, new BigDecimal("120.00")),
                    buildTransaction("CUST002", "Bob",   baseDate, new BigDecimal("80.00")),
                    buildTransaction("CUST003", "Carol", baseDate, new BigDecimal("200.00"))
            );

            when(transactionRepository
                    .findByTransactionDateBetweenOrderByCustomerIdAscTransactionDateAsc(
                            any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(txList);

            List<RewardsSummary> summaries = rewardsService.getAllCustomerRewards();

            assertThat(summaries).hasSize(3);
            assertThat(summaries).extracting(RewardsSummary::getCustomerId)
                    .containsExactlyInAnyOrder("CUST001", "CUST002", "CUST003");
        }

        @Test
        @DisplayName("Returns empty list when no transactions exist")
        void noTransactions_returnsEmptyList() {
            when(transactionRepository
                    .findByTransactionDateBetweenOrderByCustomerIdAscTransactionDateAsc(
                            any(LocalDate.class), any(LocalDate.class)))
                    .thenReturn(Collections.emptyList());

            List<RewardsSummary> summaries = rewardsService.getAllCustomerRewards();
            assertThat(summaries).isEmpty();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Creates a {@link Transaction} test fixture without a persisted ID.
     */
    private Transaction buildTransaction(String customerId, String customerName,
                                          LocalDate date, BigDecimal amount) {
        return Transaction.builder()
                .customerId(customerId)
                .customerName(customerName)
                .transactionDate(date)
                .amount(amount)
                .build();
    }
}
