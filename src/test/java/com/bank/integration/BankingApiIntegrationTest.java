package com.bank.integration;

import com.bank.dto.AccountRequest;
import com.bank.dto.AccountResponse;
import com.bank.dto.TransactionRequest;
import com.bank.model.Account;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class BankingApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private AccountResponse createdAccount;

    @BeforeEach
    void setUp() throws Exception {
        // Create an account for testing transactions
        AccountRequest request = new AccountRequest(
                "Test Owner",
                "test-" + UUID.randomUUID().toString() + "@example.com",
                Account.AccountType.CHECKING,
                "EUR"
        );

        MvcResult result = mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        createdAccount = objectMapper.readValue(result.getResponse().getContentAsString(), AccountResponse.class);
    }

    @Test
    void shouldCreateAccount() throws Exception {
        AccountRequest request = new AccountRequest(
                "Jane Doe",
                "jane.doe@example.com",
                Account.AccountType.SAVINGS,
                "USD"
        );

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerName").value("Jane Doe"))
                .andExpect(jsonPath("$.email").value("jane.doe@example.com"))
                .andExpect(jsonPath("$.accountType").value("SAVINGS"))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void shouldListAccounts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void shouldDepositMoney() throws Exception {
        BigDecimal depositAmount = new BigDecimal("100.50");
        TransactionRequest request = new TransactionRequest(depositAmount, "Birthday Gift", "REF-001");

        mockMvc.perform(post("/api/v1/accounts/" + createdAccount.getId() + "/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.50));

        // Verify transaction history
        mockMvc.perform(get("/api/v1/accounts/" + createdAccount.getId() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("CREDIT"))
                .andExpect(jsonPath("$.content[0].amount").value(100.50))
                .andExpect(jsonPath("$.content[0].description").value("Birthday Gift"));
    }

    @Test
    void shouldWithdrawMoney() throws Exception {
        // First deposit 500
        BigDecimal depositAmount = new BigDecimal("500.00");
        mockMvc.perform(post("/api/v1/accounts/" + createdAccount.getId() + "/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransactionRequest(depositAmount, "Deposit", "REF-002"))))
                .andExpect(status().isOk());

        // Then withdraw 200
        BigDecimal withdrawalAmount = new BigDecimal("200.00");
        TransactionRequest withdrawRequest = new TransactionRequest(withdrawalAmount, "ATM Withdrawal", "REF-003");

        mockMvc.perform(post("/api/v1/accounts/" + createdAccount.getId() + "/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(withdrawRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(300.00));

        // Verify transaction history
        mockMvc.perform(get("/api/v1/accounts/" + createdAccount.getId() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("DEBIT"))
                .andExpect(jsonPath("$.content[0].amount").value(200.00))
                .andExpect(jsonPath("$.content[0].description").value("ATM Withdrawal"));
    }

    @Test
    void shouldFailWithdrawalWithInsufficientFunds() throws Exception {
        BigDecimal withdrawalAmount = new BigDecimal("1000.00");
        TransactionRequest withdrawRequest = new TransactionRequest(withdrawalAmount, "Large Withdrawal", "REF-004");

        mockMvc.perform(post("/api/v1/accounts/" + createdAccount.getId() + "/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(withdrawRequest)))
                .andExpect(status().isBadRequest()); // Assuming GlobalExceptionHandler maps RuntimeException to 400 or similar
    }
}
