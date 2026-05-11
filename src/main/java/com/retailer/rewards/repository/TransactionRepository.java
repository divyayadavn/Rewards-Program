package com.retailer.rewards.repository;

import com.retailer.rewards.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;



@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByCustomerIdOrderByTransactionDateAsc(String customerId);

    List<Transaction> findByTransactionDateBetweenOrderByCustomerIdAscTransactionDateAsc(
            LocalDate startDate, LocalDate endDate);

    List<Transaction> findByCustomerIdAndTransactionDateBetweenOrderByTransactionDateAsc(
            String customerId, LocalDate startDate, LocalDate endDate);

    @Query("SELECT DISTINCT t.customerId FROM Transaction t")
    List<String> findDistinctCustomerIds();

    boolean existsByCustomerId(@Param("customerId") String customerId);
}
