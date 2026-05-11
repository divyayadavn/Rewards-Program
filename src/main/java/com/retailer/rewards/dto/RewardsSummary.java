package com.retailer.rewards.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RewardsSummary {


    private String customerId;

    private String customerName;

    private Map<String, Long> monthlyPoints;

    private Long totalPoints;
}
