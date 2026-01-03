package com.jmc.ledger.service;

import static java.time.ZoneOffset.UTC;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.common.exception.ValidationException;
import com.jmc.ledger.domain.BalanceSnapshot;
import com.jmc.ledger.domain.Transaction;
import com.jmc.ledger.repository.AccountRepository;
import com.jmc.ledger.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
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
public class BalanceService {

  private final TransactionRepository transactionRepository;
  private final AccountRepository accountRepository;

  @Value("${ledger-features.prediction-test-mode}")
  private boolean predictionTestMode;

  /**
   * Calculates and returns the account balance as of a specific point in time.
   * The balance is computed by summing all transactions up to the specified timestamp.
   * If asOf is null, uses the current timestamp.
   *
   * @param accountId the unique identifier of the account
   * @param asOf      the point in time for balance calculation (nullable, defaults to now)
   * @return a balance snapshot containing the calculated balance, transaction count, and metadata
   * @throws AccountNotFoundException if no account exists with the given ID
   * @throws ValidationException      if the balance is in the future, unless we are in prediction test mode
   */
  @Transactional(readOnly = true)
  public BalanceSnapshot getBalance(UUID accountId, OffsetDateTime asOf) {
    Instant asOfInstant = asOf != null ? asOf.toInstant() : Instant.now();

    if (!predictionTestMode && asOfInstant.isAfter(Instant.now().plus(1, ChronoUnit.DAYS))) {
      throw new ValidationException("Cannot fetch future balances. Use prediction endpoint.");
    }

    log.debug("Calculating balance for account {} as of {}", accountId, asOfInstant);

    accountRepository.findById(accountId)
        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));

    List<Transaction> transactions = transactionRepository
        .findByAccountIdUpToTimestamp(accountId, asOfInstant);

    BigDecimal balance = transactions.stream()
        .map(Transaction::getAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    return BalanceSnapshot.builder()
        .accountId(accountId)
        .asOf(OffsetDateTime.ofInstant(asOfInstant, UTC))
        .balance(balance)
        .transactionCount(transactions.size())
        .build();
  }
}