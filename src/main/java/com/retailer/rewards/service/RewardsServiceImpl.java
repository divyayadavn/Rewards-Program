package com.retailer.rewards.service;

import com.retailer.rewards.dto.RewardsSummary;
import com.retailer.rewards.exception.CustomerNotFoundException;
import com.retailer.rewards.model.Transaction;
import com.retailer.rewards.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link RewardsService}.
 *
 * <p>Retrieves transactions from the database for the three most recent calendar months
 * (dynamically determined at runtime — no hard-coded month values), groups them by
 * customer and month, applies the rewards formula, and returns fully aggregated summaries.
 *
 * <p><b>Rewards formula:</b>
 * <pre>
 *   points = max(0, 2 * (amount - 100)) + max(0, min(amount, 100) - 50)
 * </pre>
 *
 * @author Rewards Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RewardsServiceImpl implements RewardsService {


    private static final double LOWER_THRESHOLD = 50.0;


    private static final double UPPER_THRESHOLD = 100.0;


    private static final int MONTHS_TO_LOOK_BACK = 3;

    private final TransactionRepository transactionRepository;


    @Override
    public List<RewardsSummary> getAllCustomerRewards() {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(MONTHS_TO_LOOK_BACK).withDayOfMonth(1);

        log.info("Fetching all customer rewards from {} to {}", startDate, endDate);

        List<Transaction> transactions =
                transactionRepository
                        .findByTransactionDateBetweenOrderByCustomerIdAscTransactionDateAsc(
                                startDate, endDate);

        Map<String, List<Transaction>> byCustomer =
                transactions.stream()
                        .collect(Collectors.groupingBy(Transaction::getCustomerId));

        List<RewardsSummary> summaries = new ArrayList<>();
        for (Map.Entry<String, List<Transaction>> entry : byCustomer.entrySet()) {
            summaries.add(buildSummary(entry.getKey(), entry.getValue()));
        }

        log.info("Calculated rewards for {} customers", summaries.size());
        return summaries;
    }

    @Override
    public RewardsSummary getRewardsByCustomerId(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID must not be null or blank");
        }

        log.info("Fetching rewards for customer: {}", customerId);

        if (!transactionRepository.existsByCustomerId(customerId)) {
            throw new CustomerNotFoundException(
                    "No transactions found for customer ID: " + customerId);
        }

        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusMonths(MONTHS_TO_LOOK_BACK).withDayOfMonth(1);

        List<Transaction> transactions =
                transactionRepository
                        .findByCustomerIdAndTransactionDateBetweenOrderByTransactionDateAsc(
                                customerId, startDate, endDate);

        return buildSummary(customerId, transactions);
    }


    @Override
    public long calculatePointsForAmount(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException(
                    "Purchase amount must not be negative, but was: " + amount);
        }

        if (amount <= LOWER_THRESHOLD) {
            return 0L;
        }

        long points = 0L;

        // 1 point per dollar between $50 and $100
        double tier1Amount = Math.min(amount, UPPER_THRESHOLD) - LOWER_THRESHOLD;
        points += (long) tier1Amount;

        // 2 points per dollar above $100
        if (amount > UPPER_THRESHOLD) {
            double tier2Amount = amount - UPPER_THRESHOLD;
            points += 2L * (long) tier2Amount;
        }

        log.debug("Amount: ${} -> {} points", amount, points);
        return points;
    }



    private RewardsSummary buildSummary(String customerId, List<Transaction> transactions) {
        String customerName = transactions.isEmpty()
                ? "Unknown"
                : transactions.get(0).getCustomerName();

        // Group transactions by "YYYY-MMMM" month key
        Map<String, Long> monthlyPoints = new LinkedHashMap<>();

        for (Transaction tx : transactions) {
            String monthKey = buildMonthKey(tx.getTransactionDate());
            long points = calculatePointsForAmount(tx.getAmount().doubleValue());
            monthlyPoints.merge(monthKey, points, Long::sum);
        }

        long totalPoints = monthlyPoints.values().stream()
                .mapToLong(Long::longValue)
                .sum();

        log.info("Customer {} ({}) earned {} total points across {} months",
                customerId, customerName, totalPoints, monthlyPoints.size());

        return RewardsSummary.builder()
                .customerId(customerId)
                .customerName(customerName)
                .monthlyPoints(monthlyPoints)
                .totalPoints(totalPoints)
                .build();
    }


    private String buildMonthKey(LocalDate date) {
        String monthName = date.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                .toUpperCase(Locale.ENGLISH);
        return date.getYear() + "-" + monthName;
    }
}
