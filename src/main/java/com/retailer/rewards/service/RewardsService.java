package com.retailer.rewards.service;

import com.retailer.rewards.dto.RewardsSummary;

import java.util.List;


public interface RewardsService {


    List<RewardsSummary> getAllCustomerRewards();

    RewardsSummary getRewardsByCustomerId(String customerId);

    long calculatePointsForAmount(double amount);
}
