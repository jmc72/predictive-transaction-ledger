package com.jmc.ledger.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.ledger.domain.Account;
import com.jmc.ledger.domain.Transaction;
import com.jmc.ledger.repository.AccountRepository;
import com.jmc.ledger.repository.TransactionRepository;
import com.jmc.rest.model.TransactionRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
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
class TransactionServiceTest {

  @Mock
  private TransactionRepository transactionRepository;

  @Mock
  private AccountRepository accountRepository;

  @InjectMocks
  private TransactionService transactionService;

  private Account testAccount;
  private Transaction testTransaction;
  private TransactionRequest testRequest;
  private UUID testAccountId;
  private UUID testTransactionId;

  @BeforeEach
  void setUp() {
    testAccountId = UUID.randomUUID();
    testTransactionId = UUID.randomUUID();

    testAccount = Account.builder()
        .id(testAccountId)
        .name("Test Account")
        .createdAt(Instant.now())
        .build();

    testTransaction = Transaction.builder()
        .id(testTransactionId)
        .account(testAccount)
        .transactionTimestamp(Instant.parse("2024-01-01T10:00:00Z"))
        .postedAt(Instant.parse("2024-01-01T10:05:00Z"))
        .amount(new BigDecimal("100.50"))
        .description("Sainsburys Forestside 1234")
        .createdAt(Instant.now())
        .build();

    testRequest = TransactionRequest.builder()
        .transactionTimestamp(OffsetDateTime.parse("2024-01-01T10:00:00Z"))
        .amount(new BigDecimal("100.50"))
        .description("Sainsburys Forestside 2345")
        .build();
  }

  @Test
  void shouldCreateTransaction() {
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.of(testAccount));
    doReturn(testTransaction).when(transactionRepository).save(any(Transaction.class));

    Transaction result = transactionService.addTransaction(testAccountId, testRequest);

    assertThat(result.getId()).isEqualTo(testTransactionId);
    assertThat(result.getAccount().getId()).isEqualTo(testAccountId);
    assertThat(result.getAmount()).isEqualTo(new BigDecimal("100.50"));
    assertThat(result.getDescription()).isEqualTo("Sainsburys Forestside 1234");

    verify(accountRepository).findById(testAccountId);
    verify(transactionRepository).save(any(Transaction.class));
  }

  @Test
  void shouldThrowWhenAccountNotFound() {
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> transactionService.addTransaction(testAccountId, testRequest))
        .isInstanceOf(AccountNotFoundException.class)
        .hasMessageContaining("Account not found: " + testAccountId);

    verify(accountRepository).findById(testAccountId);
    verify(transactionRepository, never()).save(any());
  }

  @Test
  void shouldHandleRecurring() {
    TransactionRequest recurringRequest = TransactionRequest.builder()
        .transactionTimestamp(OffsetDateTime.parse("2024-01-01T10:00:00Z"))
        .amount(new BigDecimal("2000.00"))
        .description("BigCorp pay #1234")
        .build();

    Transaction recurringTransaction = Transaction.builder()
        .id(testTransactionId)
        .account(testAccount)
        .transactionTimestamp(Instant.parse("2024-01-01T10:00:00Z"))
        .postedAt(Instant.now())
        .amount(new BigDecimal("2000.00"))
        .description("BigCorp pay #1234")
        .createdAt(Instant.now())
        .build();

    when(accountRepository.findById(testAccountId)).thenReturn(Optional.of(testAccount));
    when(transactionRepository.save(any(Transaction.class))).thenReturn(recurringTransaction);

    Transaction result = transactionService.addTransaction(testAccountId, recurringRequest);

    assertThat(result.getId()).isEqualTo(testTransactionId);

    verify(transactionRepository).save(argThat(transaction ->
        "BigCorp pay #1234".equals(transaction.getDescription())
    ));
  }

  @Test
  void shouldReturnAllTransactions() {
    List<Transaction> transactions = Collections.singletonList(testTransaction);
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.of(testAccount));
    when(transactionRepository.findByAccountIdOrderByTransactionTimestampAsc(testAccountId))
        .thenReturn(transactions);

    List<Transaction> result = transactionService.getTransactions(testAccountId, null, null);

    assertThat(result).hasSize(1);
    assertThat(result).extracting(Transaction::getId).containsExactly(testTransactionId);
    assertThat(result).extracting(r -> r.getAccount().getId()).containsExactly(testAccountId);

    verify(transactionRepository).findByAccountIdOrderByTransactionTimestampAsc(testAccountId);
    verify(transactionRepository, never()).findByAccountIdBetween(any(), any(), any());
  }

  @Test
  void shouldReturnFiltered() {
    OffsetDateTime start = OffsetDateTime.parse("2024-01-01T00:00:00Z");
    OffsetDateTime end = OffsetDateTime.parse("2024-01-31T23:59:59Z");
    List<Transaction> transactions = Collections.singletonList(testTransaction);

    when(accountRepository.findById(testAccountId)).thenReturn(Optional.of(testAccount));
    when(transactionRepository.findByAccountIdBetween(
        eq(testAccountId), eq(start.toInstant()), eq(end.toInstant())))
        .thenReturn(transactions);

    List<Transaction> result = transactionService.getTransactions(testAccountId, start, end);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getId()).isEqualTo(testTransactionId);

    verify(transactionRepository).findByAccountIdBetween(testAccountId, start.toInstant(), end.toInstant());
    verify(transactionRepository, never()).findByAccountIdOrderByTransactionTimestampAsc(any());
  }

  @Test
  void shouldReturnEmptyList() {
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.of(testAccount));

    when(transactionRepository.findByAccountIdOrderByTransactionTimestampAsc(testAccountId))
        .thenReturn(Collections.emptyList());

    List<Transaction> result = transactionService.getTransactions(testAccountId, null, null);

    assertThat(result).isEmpty();

    verify(transactionRepository).findByAccountIdOrderByTransactionTimestampAsc(testAccountId);
  }
}