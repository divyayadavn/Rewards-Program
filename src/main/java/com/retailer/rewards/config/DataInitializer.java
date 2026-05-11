package com.retailer.rewards.config;

import com.retailer.rewards.model.Transaction;
import com.retailer.rewards.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;


@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final TransactionRepository transactionRepository;

    @Override
    public void run(String... args) {
        if (transactionRepository.count() > 0) {
            log.info("Database already contains data — skipping seed.");
            return;
        }

        LocalDate today = LocalDate.now();
        LocalDate month1 = today.minusMonths(2).withDayOfMonth(1);  // 2 months ago
        LocalDate month2 = today.minusMonths(1).withDayOfMonth(1);  // 1 month ago
        LocalDate month3 = today.withDayOfMonth(1);                  // current month

        List<Transaction> transactions = List.of(

                // ── Customer 1: TestUser1 (CUST001) ──────────────────────────
                // Month 1
                buildTx("CUST001", "TestUser1", month1.plusDays(4),  new BigDecimal("120.00")),
                buildTx("CUST001", "TestUser1", month1.plusDays(14), new BigDecimal("75.50")),
                buildTx("CUST001", "TestUser1", month1.plusDays(22), new BigDecimal("200.00")),
                // Month 2
                buildTx("CUST001", "TestUser1", month2.plusDays(3),  new BigDecimal("55.00")),
                buildTx("CUST001", "TestUser1", month2.plusDays(17), new BigDecimal("130.75")),
                // Month 3 (current)
                buildTx("CUST001", "TestUser1", month3.plusDays(1),  new BigDecimal("89.99")),
                buildTx("CUST001", "TestUser1", month3.plusDays(10), new BigDecimal("250.00")),

                // ── Customer 2: TestUser2 (CUST002) ──────────────────────────────
                // Month 1
                buildTx("CUST002", "TestUser2", month1.plusDays(6),  new BigDecimal("45.00")),   // no points
                buildTx("CUST002", "TestUser2", month1.plusDays(16), new BigDecimal("110.00")),
                // Month 2
                buildTx("CUST002", "TestUser2", month2.plusDays(8),  new BigDecimal("65.00")),
                buildTx("CUST002", "TestUser2", month2.plusDays(20), new BigDecimal("95.00")),
                buildTx("CUST002", "TestUser2", month2.plusDays(25), new BigDecimal("175.50")),
                // Month 3 (current)
                buildTx("CUST002", "TestUser2", month3.plusDays(5),  new BigDecimal("30.00")),   // no points
                buildTx("CUST002", "TestUser2", month3.plusDays(12), new BigDecimal("102.00")),

                // ── Customer 3: TestUser2 (CUST003) ────────────────────────────
                // Month 1
                buildTx("CUST003", "TestUser3", month1.plusDays(19), new BigDecimal("49.99")),  // no points
                // Month 2
                buildTx("CUST003", "TestUser3", month2.plusDays(7),  new BigDecimal("150.00")),
                buildTx("CUST003", "TestUser3", month2.plusDays(21), new BigDecimal("80.00")),
                // Month 3 (current)
                buildTx("CUST003", "TestUser3", month3.plusDays(3),  new BigDecimal("125.00")),
                buildTx("CUST003", "TestUser3", month3.plusDays(9),  new BigDecimal("60.00")),
                buildTx("CUST003", "TestUser3", month3.plusDays(15), new BigDecimal("210.00")),

                // ── Customer 4: TestUser4 (CUST004) ────────────────────────────
                // Month 1 — only small purchases; should earn 0 points this month
                buildTx("CUST004", "TestUser4", month1.plusDays(11), new BigDecimal("25.00")),
                buildTx("CUST004", "TestUser4", month1.plusDays(27), new BigDecimal("40.00")),
                // Month 2
                buildTx("CUST004", "TestUser4", month2.plusDays(4),  new BigDecimal("100.00")), // exactly $100 = 50 pts
                buildTx("CUST004", "TestUser4", month2.plusDays(18), new BigDecimal("50.00")),  // exactly $50  =  0 pts
                // Month 3 (current)
                buildTx("CUST004", "TestUser4", month3.plusDays(7),  new BigDecimal("101.00")), // 1 dollar over

                // ── Customer 5: TestUser5 (CUST005) ───────────────────────────
                // Month 1
                buildTx("CUST005", "TestUser5", month1.plusDays(5),  new BigDecimal("500.00")),
                buildTx("CUST005", "TestUser5", month1.plusDays(15), new BigDecimal("350.00")),
                // Month 2
                buildTx("CUST005", "TestUser5", month2.plusDays(10), new BigDecimal("75.00")),
                buildTx("CUST005", "TestUser5", month2.plusDays(22), new BigDecimal("1000.00")),
                // Month 3 (current)
                buildTx("CUST005", "TestUser5", month3.plusDays(2),  new BigDecimal("220.00")),
                buildTx("CUST005", "TestUser5", month3.plusDays(13), new BigDecimal("185.99"))
        );

        transactionRepository.saveAll(transactions);
        log.info("Seeded {} sample transactions for 5 customers across 3 months.",
                transactions.size());
    }

    private Transaction buildTx(String customerId, String customerName,
                                 LocalDate transactionDate, BigDecimal amount) {
        return Transaction.builder()
                .customerId(customerId)
                .customerName(customerName)
                .transactionDate(transactionDate)
                .amount(amount)
                .build();
    }
}
