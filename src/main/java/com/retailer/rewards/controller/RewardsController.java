package com.retailer.rewards.controller;

import com.retailer.rewards.dto.RewardsSummary;
import com.retailer.rewards.service.RewardsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposing endpoints for the Retailer Rewards Program API.
 */
@Slf4j
@RestController
@RequestMapping("/api/rewards")
@RequiredArgsConstructor
public class RewardsController {

    private final RewardsService rewardsService;

    /**
     * Retrieves the rewards summary for all customers over the last three calendar months.*

     */
    @GetMapping
    public ResponseEntity<List<RewardsSummary>> getAllRewards() {
        log.info("GET /api/rewards - fetching rewards for all customers");
        List<RewardsSummary> summaries = rewardsService.getAllCustomerRewards();
        return ResponseEntity.ok(summaries);
    }

    /**
     * Retrieves the rewards summary for a single customer over the last three calendar months.
     */
    @GetMapping("/{customerId}")
    public ResponseEntity<RewardsSummary> getRewardsByCustomer(
            @PathVariable String customerId) {
        log.info("GET /api/rewards/{} - fetching rewards for customer", customerId);
        RewardsSummary summary = rewardsService.getRewardsByCustomerId(customerId);
        return ResponseEntity.ok(summary);
    }

    /**
     * Calculates the reward points that would be earned for a given purchase amount.
     */
    @GetMapping("/calculate")
    public ResponseEntity<Long> calculatePoints(@RequestParam double amount) {
        log.info("GET /api/rewards/calculate?amount={}", amount);
        long points = rewardsService.calculatePointsForAmount(amount);
        return ResponseEntity.ok(points);
    }
}
