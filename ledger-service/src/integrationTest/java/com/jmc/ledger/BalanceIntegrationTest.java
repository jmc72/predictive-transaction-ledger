package com.jmc.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jmc.ledger.repository.AccountRepository;
import com.jmc.ledger.repository.TransactionRepository;
import com.jmc.rest.model.AccountRequest;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.model.TransactionRequest;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.HttpClientErrorException;

@DisplayName("Balance API Integration Tests - Using Generated Clients")
class BalanceIntegrationTest extends IntegrationTestBase {

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private TransactionRepository transactionRepository;

  private UUID accountId;

  @BeforeEach
  void setUpAccount() {
    accountId = createAccount("Test Account");
  }

  @AfterEach
  void cleanUp() {
    transactionRepository.deleteAll();
    accountRepository.deleteAll();
  }

  @Test
  @DisplayName("Should calculate current balance correctly")
  void testGetCurrentBalance() {
    addTransaction(accountId, "2024-12-01T10:00:00Z", "1000.00");
    addTransaction(accountId, "2024-12-02T10:00:00Z", "500.00");
    addTransaction(accountId, "2024-12-03T10:00:00Z", "-200.00");

    BalanceResponse balance = balancesApi.getBalance(accountId, null);

    assertThat(balance.getAccountId()).isEqualTo(accountId);
    assertThat(balance.getBalance()).isEqualByComparingTo(new BigDecimal("1300.00"));
    assertThat(balance.getTransactionCount()).isEqualTo(3);
    assertThat(balance.getAsOf()).isNotNull();
  }

  @Test
  @DisplayName("Should calculate historical balance as of specific date")
  void testGetBalanceAsOf() {
    addTransaction(accountId, "2024-11-01T10:00:00Z", "1000.00");
    addTransaction(accountId, "2024-11-15T10:00:00Z", "500.00");
    addTransaction(accountId, "2024-12-01T10:00:00Z", "-200.00");
    addTransaction(accountId, "2024-12-15T10:00:00Z", "300.00");

    OffsetDateTime asOf = OffsetDateTime.of(2024, 11, 20, 0, 0, 0, 0, ZoneOffset.UTC);

    BalanceResponse balance = balancesApi.getBalance(accountId, asOf);

    assertThat(balance.getBalance()).isEqualByComparingTo(new BigDecimal("1500.00"));
    assertThat(balance.getTransactionCount()).isEqualTo(2);
  }

  @Test
  @DisplayName("Should return zero balance for account with no transactions")
  void testGetBalanceEmptyAccount() {
    UUID emptyAccountId = createAccount("Empty Account");

    BalanceResponse balance = balancesApi.getBalance(emptyAccountId, null);

    assertThat(balance.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(balance.getTransactionCount()).isZero();
  }

  @Test
  @DisplayName("Should handle negative balance correctly")
  void testGetNegativeBalance() {
    addTransaction(accountId, "2024-12-01T10:00:00Z", "100.00");
    addTransaction(accountId, "2024-12-02T10:00:00Z", "-500.00");

    BalanceResponse balance = balancesApi.getBalance(accountId, null);

    assertThat(balance.getBalance()).isEqualByComparingTo(new BigDecimal("-400.00"));
    assertThat(balance.getTransactionCount()).isEqualTo(2);
  }

  @Test
  @DisplayName("Should return 404 for balance of non-existent account")
  void testGetBalanceNonExistentAccount() {
    assertThatThrownBy(() ->
        balancesApi.getBalance(UUID.randomUUID(), null))
        .isInstanceOf(HttpClientErrorException.NotFound.class);
  }

  private UUID createAccount(String name) {
    AccountRequest request = AccountRequest.builder()
        .name(name)
        .build();
    return accountsApi.createAccount(request).getId();
  }

  private void addTransaction(UUID accountId, String timestamp, String amount) {
    TransactionRequest request = TransactionRequest.builder()
        .transactionTimestamp(OffsetDateTime.parse(timestamp))
        .amount(new BigDecimal(amount))
        .description("Test transaction")
        .build();

    transactionsApi.addTransaction(accountId, request);
  }
}