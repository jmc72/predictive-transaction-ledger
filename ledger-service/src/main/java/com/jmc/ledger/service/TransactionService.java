package com.jmc.ledger.service;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.common.exception.ValidationException;
import com.jmc.ledger.domain.Account;
import com.jmc.ledger.domain.Transaction;
import com.jmc.ledger.repository.AccountRepository;
import com.jmc.ledger.repository.TransactionRepository;
import com.jmc.rest.model.TransactionRequest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

  private final TransactionRepository transactionRepository;
  private final AccountRepository accountRepository;

  @Value("${ledger-features.prediction-test-mode}")
  private boolean predictionTestMode;

  /**
   * Adds a new transaction to the specified account.
   *
   * @param accountId the unique identifier of the account
   * @param request   the transaction details including amount, type, and optional recurrence pattern
   * @return the created transaction with generated ID and timestamp
   * @throws AccountNotFoundException if no account exists with the given ID
   * @throws ValidationException      if the transaction is in the future, unless we are in prediction test mode
   */
  @Transactional
  public Transaction addTransaction(UUID accountId, TransactionRequest request) {
    if (!predictionTestMode && request.getTransactionTimestamp().isAfter(OffsetDateTime.now().plusDays(1))) {
      throw new ValidationException("Cannot create transactions in the future");
    }

    log.info("Adding transaction to account {}: amount={}, desc={}",
        accountId, request.getAmount(), request.getDescription());

    Account account = accountRepository.findById(accountId)
        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));

    Transaction transaction = Transaction.builder()
        .account(account)
        .transactionTimestamp(request.getTransactionTimestamp().toInstant())
        .amount(request.getAmount())
        .description(request.getDescription())
        .build();

    return transactionRepository.save(transaction);
  }

  /**
   * Retrieves transactions for a specific account within an optional date range.
   * If start and end dates are provided, returns transactions within that range.
   * If dates are null, returns all transactions for the account.
   *
   * @param accountId the unique identifier of the account
   * @param start     the start date/time for filtering transactions (inclusive, nullable)
   * @param end       the end date/time for filtering transactions (inclusive, nullable)
   * @return a list of transactions ordered by transaction timestamp
   */
  @Transactional(readOnly = true)
  public List<Transaction> getTransactions(UUID accountId, OffsetDateTime start, OffsetDateTime end) {
    log.debug("Fetching transactions for account: {}", accountId);

    accountRepository.findById(accountId)
        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));

    List<Transaction> transactions;

    if (start != null && end != null) {
      transactions = transactionRepository.findByAccountIdBetween(
          accountId, start.toInstant(), end.toInstant());
    } else {
      transactions = transactionRepository.findByAccountIdOrderByTransactionTimestampAsc(accountId);
    }

    return transactions;
  }
}