package com.jmc.ledger.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.ledger.domain.Account;
import com.jmc.ledger.domain.BalanceSnapshot;
import com.jmc.ledger.domain.Transaction;
import com.jmc.ledger.repository.AccountRepository;
import com.jmc.ledger.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class BalanceServiceTest {

  @Mock
  private TransactionRepository transactionRepository;

  @Mock
  private AccountRepository accountRepository;

  @InjectMocks
  private BalanceService balanceService;

  private Account testAccount;
  private UUID testAccountId;

  @BeforeEach
  void setUp() {
    testAccountId = UUID.randomUUID();

    testAccount = Account.builder()
        .id(testAccountId)
        .name("Test Account")
        .createdAt(Instant.now())
        .build();

    setupMockRepositories();
  }

  @Test
  void shouldCalculateBalanceCorrectly() {
    OffsetDateTime asOf = OffsetDateTime.parse("2025-12-25T12:00:00Z");

    List<Transaction> transactions = Arrays.asList(
        createTransaction(new BigDecimal("1000.00"), "2025-12-24T10:00:00Z"),
        createTransaction(new BigDecimal("-200.50"), "2025-12-25T09:30:00Z"),
        createTransaction(new BigDecimal("500.75"), "2025-12-25T11:15:00Z")
    );

    when(transactionRepository.findByAccountIdUpToTimestamp(
        eq(testAccountId), eq(asOf.toInstant()))).thenReturn(transactions);

    BalanceSnapshot result = balanceService.getBalance(testAccountId, asOf);

    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getAsOf()).isEqualTo(asOf);
    assertThat(result.getBalance()).isEqualTo(new BigDecimal("1300.25"));
    assertThat(result.getTransactionCount()).isEqualTo(3);

    verify(accountRepository).findById(testAccountId);
    verify(transactionRepository).findByAccountIdUpToTimestamp(testAccountId, asOf.toInstant());
  }

  @Test
  void shouldUseCurrentTimeWhenAsOfIsNull() {
    List<Transaction> transactions = Collections.singletonList(
        createTransaction(new BigDecimal("500.00"), "2025-12-25T10:00:00Z")
    );

    when(transactionRepository.findByAccountIdUpToTimestamp(eq(testAccountId), any(Instant.class)))
        .thenReturn(transactions);

    BalanceSnapshot result = balanceService.getBalance(testAccountId, null);

    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getBalance()).isEqualTo(new BigDecimal("500.00"));
    assertThat(result.getTransactionCount()).isEqualTo(1);
    assertThat(result.getAsOf()).isNotNull();

    verify(accountRepository).findById(testAccountId);
    verify(transactionRepository).findByAccountIdUpToTimestamp(eq(testAccountId), any(Instant.class));
  }

  @Test
  void shouldReturnZeroForNoTransactions() {
    OffsetDateTime asOf = OffsetDateTime.parse("2025-12-25T12:00:00Z");

    when(transactionRepository.findByAccountIdUpToTimestamp(
        eq(testAccountId), eq(asOf.toInstant()))).thenReturn(Collections.emptyList());

    BalanceSnapshot result = balanceService.getBalance(testAccountId, asOf);

    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getAsOf()).isEqualTo(asOf);
    assertThat(result.getBalance()).isEqualTo(BigDecimal.ZERO);
    assertThat(result.getTransactionCount()).isEqualTo(0);
  }

  @Test
  void shouldThrowWhenAccountNotFound() {
    OffsetDateTime asOf = OffsetDateTime.parse("2025-12-25T12:00:00Z");
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> balanceService.getBalance(testAccountId, asOf))
        .isInstanceOf(AccountNotFoundException.class)
        .hasMessageContaining("Account not found: " + testAccountId);

    verify(accountRepository).findById(testAccountId);
    verify(transactionRepository, never()).findByAccountIdUpToTimestamp(any(), any());
  }

  @Test
  void shouldHandleNegativeBalances() {
    OffsetDateTime asOf = OffsetDateTime.parse("2026-01-01T00:00:00Z");

    List<Transaction> transactions = Arrays.asList(
        createTransaction(new BigDecimal("100.00"), "2025-12-25T10:00:00Z"),
        createTransaction(new BigDecimal("-250.00"), "2025-12-26T14:30:00Z")
    );

    when(transactionRepository.findByAccountIdUpToTimestamp(
        eq(testAccountId), eq(asOf.toInstant()))).thenReturn(transactions);

    BalanceSnapshot result = balanceService.getBalance(testAccountId, asOf);

    assertThat(result.getBalance()).isEqualTo(new BigDecimal("-150.00"));
    assertThat(result.getTransactionCount()).isEqualTo(2);
  }

  private void setupMockRepositories() {
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.of(testAccount));
  }

  private Transaction createTransaction(BigDecimal amount, String timestamp) {
    return Transaction.builder()
        .id(UUID.randomUUID())
        .account(testAccount)
        .transactionTimestamp(Instant.parse(timestamp))
        .postedAt(Instant.now())
        .amount(amount)
        .createdAt(Instant.now())
        .build();
  }
}