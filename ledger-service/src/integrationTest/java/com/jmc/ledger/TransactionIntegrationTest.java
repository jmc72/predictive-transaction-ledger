package com.jmc.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jmc.ledger.repository.AccountRepository;
import com.jmc.ledger.repository.TransactionRepository;
import com.jmc.rest.model.AccountRequest;
import com.jmc.rest.model.TransactionRequest;
import com.jmc.rest.model.TransactionResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.HttpClientErrorException;

@DisplayName("Transaction API Integration Tests - Using Generated Clients")
class TransactionIntegrationTest extends IntegrationTestBase {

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
  @DisplayName("Should add a transaction to an account")
  void testAddTransaction() {
    TransactionRequest request = TransactionRequest.builder()
        .transactionTimestamp(OffsetDateTime.of(2024, 12, 1, 10, 0, 0, 0, ZoneOffset.UTC))
        .amount(new BigDecimal("1000.50"))
        .description("Initial deposit")
        .build();

    TransactionResponse response = transactionsApi.addTransaction(accountId, request);

    assertThat(response.getAccountId()).isEqualTo(accountId);
    assertThat(response.getAmount()).isEqualByComparingTo(new BigDecimal("1000.50"));
    assertThat(response.getDescription()).isEqualTo("Initial deposit");
    assertThat(response.getPostedAt()).isNotNull();
    assertThat(response.getCreatedAt()).isNotNull();
  }

  @Test
  @DisplayName("Should get all transactions for an account")
  void testGetTransactions() {
    addTransaction(accountId, "2024-12-01T10:00:00Z", "1000.00");
    addTransaction(accountId, "2024-12-02T10:00:00Z", "-50.00");
    addTransaction(accountId, "2024-12-03T10:00:00Z", "200.00");

    List<TransactionResponse> transactions = transactionsApi.getTransactions(accountId, null, null);

    assertThat(transactions)
        .extracting(TransactionResponse::getAmount)
        .containsExactlyInAnyOrder(
            new BigDecimal("1000.00"),
            new BigDecimal("-50.00"),
            new BigDecimal("200.00")
        );
  }

  @Test
  @DisplayName("Should get transactions filtered by date range")
  void testGetTransactionsWithDateRange() {
    addTransaction(accountId, "2024-11-15T10:00:00Z", "100.00");
    addTransaction(accountId, "2024-12-01T10:00:00Z", "200.00");
    addTransaction(accountId, "2024-12-15T10:00:00Z", "300.00");
    addTransaction(accountId, "2024-12-31T10:00:00Z", "400.00");

    OffsetDateTime start = OffsetDateTime.of(2024, 12, 1, 0, 0, 0, 0, ZoneOffset.UTC);
    OffsetDateTime end = OffsetDateTime.of(2024, 12, 20, 0, 0, 0, 0, ZoneOffset.UTC);

    List<TransactionResponse> transactions = transactionsApi.getTransactions(accountId, start, end);

    assertThat(transactions)
        .extracting(TransactionResponse::getAmount)
        .containsExactlyInAnyOrder(
            new BigDecimal("200.00"),
            new BigDecimal("300.00")
        );
  }

  @Test
  @DisplayName("Should return empty list for account with no transactions")
  void testGetTransactionsEmptyAccount() {
    UUID emptyAccountId = createAccount("Empty Account");

    List<TransactionResponse> transactions = transactionsApi.getTransactions(emptyAccountId, null, null);

    assertThat(transactions).isEmpty();
  }

  @Test
  @DisplayName("Should return 404 for transactions of non-existent account")
  void testGetTransactionsNonExistentAccount() {
    assertThatThrownBy(() ->
        transactionsApi.getTransactions(UUID.randomUUID(), null, null))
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