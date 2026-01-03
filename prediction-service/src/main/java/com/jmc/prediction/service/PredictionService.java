package com.jmc.prediction.service;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.common.exception.PredictionNotFoundException;
import com.jmc.common.exception.ValidationException;
import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.algorithm.strategy.CombinedStrategy;
import com.jmc.prediction.domain.BalancePrediction;
import com.jmc.prediction.domain.Transaction;
import com.jmc.prediction.mapper.PredictionMapper;
import com.jmc.prediction.repository.BalancePredictionRepository;
import com.jmc.rest.client.ledger.AccountsApi;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.ledger.TransactionsApi;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.model.PredictionRequest;
import com.jmc.rest.model.TransactionResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PredictionService {

  private final BalancesApi balancesApi;
  private final TransactionsApi transactionsApi;
  private final AccountsApi accountsApi;

  private final BalancePredictionRepository predictionRepository;
  private final CombinedStrategy combinedStrategy;
  private final PredictionMapper mapper;

  /**
   * Predicts the account balance at a future point in time using historical transaction data.
   * Retrieves current balance and transaction history, applies prediction algorithms,
   * and stores the prediction with confidence metrics.
   *
   * @param accountId   the unique identifier of the account
   * @param predictFor  the future date/time to predict the balance for
   * @param predictFrom the historical start date for transaction analysis
   * @return the created prediction with expected balance, confidence range, and algorithm basis
   * @throws ValidationException      if predictFor is in the past
   * @throws AccountNotFoundException if the account does not exist
   */
  @Transactional
  public BalancePrediction predictBalance(UUID accountId, OffsetDateTime predictFor, OffsetDateTime predictFrom) {
    log.info("Predicting balance for account {} at {}", accountId, predictFor);

    if (predictFor.isBefore(OffsetDateTime.now())) {
      throw new ValidationException("Cannot predict past balances. Use balance endpoint.");
    }

    BalanceResponse balanceResponse = balancesApi.getBalance(accountId, null);
    if (balanceResponse == null) {
      throw new AccountNotFoundException("Account not found: " + accountId);
    }

    BigDecimal currentBalance = balanceResponse.getBalance();
    log.debug("Current balance: {}", currentBalance);

    List<TransactionResponse> transactionResponses = transactionsApi.getTransactions(accountId,
        predictFrom,
        OffsetDateTime.now());
    if (transactionResponses == null) {
      transactionResponses = Collections.emptyList();
    }
    log.debug("Retrieved {} transactions from ledger service", transactionResponses.size());

    List<Transaction> transactions = transactionResponses.stream()
        .map(mapper::toTransaction)
        .collect(Collectors.toList());

    PredictionResult result = combinedStrategy.predict(transactions, currentBalance, predictFor.toInstant());

    BalancePrediction prediction = BalancePrediction.builder()
        .accountId(accountId)
        .predictedFor(predictFor.toInstant())
        .predictedFrom(predictFrom.toInstant())
        .predictedBalance(result.getExpectedBalance().setScale(2, RoundingMode.HALF_UP))
        .predictedLow(result.getLowBalance().setScale(2, RoundingMode.HALF_UP))
        .predictedHigh(result.getHighBalance().setScale(2, RoundingMode.HALF_UP))
        .confidenceScore(result.getConfidence())
        .predictionBasis(result.getBasis())
        .build();

    log.info("Saving prediction: id={}, expected={}, confidence={}",
        prediction.getId(), prediction.getPredictedBalance(), prediction.getConfidenceScore());

    return predictionRepository.save(prediction);
  }

  /**
   * Retrieves a specific prediction for an account.
   *
   * @param accountId    the unique identifier of the account
   * @param predictionId the unique identifier of the prediction
   * @return the prediction with all associated data including confidence metrics
   * @throws PredictionNotFoundException if no prediction exists with the given IDs
   */
  @Transactional(readOnly = true)
  public BalancePrediction getPrediction(UUID accountId, UUID predictionId) {
    log.debug("Getting prediction for account {} and id {}", accountId, predictionId);

    return predictionRepository
        .findByIdAndAccountId(predictionId, accountId)
        .orElseThrow(() -> new PredictionNotFoundException(
            "No prediction found for account " + accountId + " and id " + predictionId));
  }

  /**
   * Retrieves all predictions for a specific account.
   * Results are ordered by prediction target date in ascending order.
   *
   * @param accountId the unique identifier of the account
   * @return a list of all predictions for the account, ordered by predicted date
   * @throws AccountNotFoundException if the account does not exist (via account validation)
   */
  @Transactional(readOnly = true)
  public List<BalancePrediction> getPredictions(UUID accountId) {
    log.debug("Getting all predictions for account: {}", accountId);

    // Validate account exists
    accountsApi.getAccount(accountId);

    return predictionRepository
        .findByAccountIdOrderByPredictedForAsc(accountId);
  }

  /**
   * Updates a prediction with verification data including actual balance and error metrics.
   * Called by the accuracy service after comparing predicted vs actual results.
   *
   * @param accountId    the unique identifier of the account
   * @param predictionId the unique identifier of the prediction to update
   * @param request      the verification data including actual balance, error percentage, and timestamp
   * @return the updated prediction with verification data populated
   * @throws PredictionNotFoundException if the prediction does not exist
   */
  @Transactional
  public BalancePrediction updateVerifiedPrediction(UUID accountId,
                                                    UUID predictionId,
                                                    PredictionRequest request) {
    BalancePrediction prediction = getPrediction(accountId, predictionId);

    BalancePrediction updatedPrediction = prediction.toBuilder()
        .actualBalance(request.getActualBalance())
        .verifiedAt(request.getVerifiedAt().toInstant())
        .errorPercentage(request.getErrorPercentage())
        .build();

    log.info("Saving verified prediction: id={}, actual={}, error={}",
        prediction.getId(), prediction.getActualBalance(), prediction.getErrorPercentage());

    return predictionRepository.save(updatedPrediction);
  }
}