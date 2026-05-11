package com.retailer.rewards.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retailer.rewards.dto.RewardsSummary;
import com.retailer.rewards.exception.CustomerNotFoundException;
import com.retailer.rewards.exception.GlobalExceptionHandler;
import com.retailer.rewards.service.RewardsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RewardsController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("RewardsController Web Layer Tests")
class RewardsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RewardsService rewardsService;

    @Nested
    @DisplayName("GET /api/rewards")
    class GetAllRewardsTests {

        @Test
        @DisplayName("Returns HTTP 200 with list of summaries")
        void getAllRewards_returnsSummaryList() throws Exception {
            RewardsSummary summary = buildSummary("CUST001", "TestUser1",
                    Map.of("2026-JANUARY", 90L, "2026-FEBRUARY", 25L), 115L);

            when(rewardsService.getAllCustomerRewards()).thenReturn(List.of(summary));

            mockMvc.perform(get("/api/rewards").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].customerId", is("CUST001")))
                    .andExpect(jsonPath("$[0].customerName", is("TestUser1")))
                    .andExpect(jsonPath("$[0].totalPoints", is(115)));
        }

        @Test
        @DisplayName("Returns HTTP 200 with empty list when no customers exist")
        void getAllRewards_emptyList() throws Exception {
            when(rewardsService.getAllCustomerRewards()).thenReturn(Collections.emptyList());

            mockMvc.perform(get("/api/rewards").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("Returns HTTP 200 with multiple customer summaries")
        void getAllRewards_multipleCustomers() throws Exception {
            List<RewardsSummary> summaries = List.of(
                    buildSummary("CUST001", "TestUser1", Map.of("2026-MARCH", 90L), 90L),
                    buildSummary("CUST002", "TestUser2",   Map.of("2026-MARCH", 25L), 25L),
                    buildSummary("CUST003", "TestUser3", Map.of("2026-MARCH", 250L), 250L)
            );

            when(rewardsService.getAllCustomerRewards()).thenReturn(summaries);

            mockMvc.perform(get("/api/rewards").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(3)));
        }
    }

    @Nested
    @DisplayName("GET /api/rewards/{customerId}")
    class GetRewardsByCustomerTests {

        @Test
        @DisplayName("Returns HTTP 200 with correct summary for existing customer")
        void existingCustomer_returnsOk() throws Exception {
            RewardsSummary summary = buildSummary("CUST001", "TestUser1",
                    Map.of("2026-FEBRUARY", 90L), 90L);

            when(rewardsService.getRewardsByCustomerId("CUST001")).thenReturn(summary);

            mockMvc.perform(get("/api/rewards/CUST001").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.customerId", is("CUST001")))
                    .andExpect(jsonPath("$.totalPoints", is(90)));
        }

        @Test
        @DisplayName("Returns HTTP 404 for unknown customer")
        void unknownCustomer_returns404() throws Exception {
            when(rewardsService.getRewardsByCustomerId("UNKNOWN"))
                    .thenThrow(new CustomerNotFoundException("No transactions found for customer ID: UNKNOWN"));

            mockMvc.perform(get("/api/rewards/UNKNOWN").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status", is(404)))
                    .andExpect(jsonPath("$.message").exists());
        }
    }

    @Nested
    @DisplayName("GET /api/rewards/calculate")
    class CalculatePointsTests {

        @Test
        @DisplayName("Returns correct points for $120 purchase")
        void validAmount_returnsCorrectPoints() throws Exception {
            when(rewardsService.calculatePointsForAmount(120.0)).thenReturn(90L);

            mockMvc.perform(get("/api/rewards/calculate")
                            .param("amount", "120")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().string("90"));
        }

        @Test
        @DisplayName("Returns 0 points for $30 purchase (below threshold)")
        void belowThreshold_returnsZero() throws Exception {
            when(rewardsService.calculatePointsForAmount(30.0)).thenReturn(0L);

            mockMvc.perform(get("/api/rewards/calculate")
                            .param("amount", "30")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().string("0"));
        }

        @Test
        @DisplayName("Returns HTTP 400 for negative amount")
        void negativeAmount_returns400() throws Exception {
            when(rewardsService.calculatePointsForAmount(-10.0))
                    .thenThrow(new IllegalArgumentException("Purchase amount must not be negative"));

            mockMvc.perform(get("/api/rewards/calculate")
                            .param("amount", "-10")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status", is(400)));
        }

        @Test
        @DisplayName("Returns HTTP 400 when amount param is missing")
        void missingAmountParam_returns400() throws Exception {
            mockMvc.perform(get("/api/rewards/calculate")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Returns HTTP 400 for non-numeric amount value")
        void nonNumericAmount_returns400() throws Exception {
            mockMvc.perform(get("/api/rewards/calculate")
                            .param("amount", "abc")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest());
        }
    }
    private RewardsSummary buildSummary(String customerId, String customerName,
                                         Map<String, Long> monthlyPoints, Long totalPoints) {
        return RewardsSummary.builder()
                .customerId(customerId)
                .customerName(customerName)
                .monthlyPoints(monthlyPoints)
                .totalPoints(totalPoints)
                .build();
    }
}
