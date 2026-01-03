package com.jmc.accuracy.service;

import com.jmc.accuracy.domain.AccuracyMetrics;
import com.jmc.accuracy.domain.Prediction;
import com.jmc.accuracy.mapper.AccuracyMapper;
import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.common.exception.PredictionNotFoundException;
import com.jmc.common.exception.ValidationException;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.prediction.PredictionsApi;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.model.PredictionResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.stat.StatUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccuracyService {

  private final BalancesApi balancesApi;
  private final PredictionsApi predictionsApi;
  private final AccuracyMapper mapper;

  @Value("${ledger-features.prediction-test-mode}")
  private boolean predictionTestMode;

  /**
   * Verifies a specific prediction by comparing predicted balance with actual balance.
   * Retrieves the actual balance at the prediction target time and calculates the error percentage.
   *
   * @param accountId    the unique identifier of the account
   * @param predictionId the unique identifier of the prediction to verify
   * @return the verified prediction with actual balance and error percentage populated
   * @throws PredictionNotFoundException if the prediction does not exist
   * @throws ValidationException         if the prediction is in the future, unless we are in prediction test mode
   * @throws AccountNotFoundException    if the account balance cannot be retrieved
   */
  public Prediction verifyPredictionById(UUID accountId, UUID predictionId) {
    log.info("Verifying prediction {} for account {}", predictionId, accountId);

    PredictionResponse predictionRecord = predictionsApi.getPrediction(accountId, predictionId);

    if (predictionRecord == null) {
      throw new PredictionNotFoundException("Prediction " + predictionId + " not found");
    }
    if (!predictionTestMode && predictionRecord.getPredictedFor().isAfter(OffsetDateTime.now().plusDays(1))) {
      throw new ValidationException("Can't verify a prediction until it is due");
    }

    return verifyOnePrediction(mapper.toPrediction(predictionRecord));
  }

  /**
   * Verifies all predictions for an account that are due for verification.
   * A prediction is due if its target date has passed and it hasn't been verified yet.
   * Continues processing even if individual predictions fail verification.
   *
   * @param accountId the unique identifier of the account
   * @return a list of successfully verified predictions with actual balances and error percentages
   */
  public List<Prediction> verifyDuePredictions(UUID accountId) {
    log.info("Verifying all due predictions for account: {}", accountId);

    // Sync
    List<PredictionResponse> allPredictionRecords = predictionsApi.getPredictions(accountId);

    if (allPredictionRecords == null || allPredictionRecords.isEmpty()) {
      return Collections.emptyList();
    }

    OffsetDateTime now = OffsetDateTime.now();
    List<Prediction> predictionsToVerify = allPredictionRecords.stream()
        .filter(r -> r.getPredictedFor().isBefore(now))
        .filter(r -> r.getActualBalance() == null)
        .map(mapper::toPrediction)
        .collect(Collectors.toList());

    List<Prediction> verified = new ArrayList<>();
    for (Prediction prediction : predictionsToVerify) {
      try {
        verified.add(verifyOnePrediction(prediction));
      } catch (RuntimeException e) {
        log.warn("Error verifying prediction {} for account {}",
            prediction.getId(), prediction.getAccountId(), e);
      }
    }

    return verified;
  }

  /**
   * Calculates comprehensive accuracy metrics for all predictions of an account.
   * Computes statistics including total/verified prediction counts, average error percentage,
   * and median error percentage for verified predictions.
   *
   * @param accountId the unique identifier of the account
   * @return accuracy metrics containing prediction counts and error statistics
   */
  public AccuracyMetrics getAccuracyMetrics(UUID accountId) {
    log.debug("Calculating accuracy metrics for account: {}", accountId);

    List<PredictionResponse> allPredictionRecords = predictionsApi.getPredictions(accountId);

    if (allPredictionRecords == null) {
      allPredictionRecords = Collections.emptyList();
    }

    List<Prediction> allPredictions = allPredictionRecords.stream()
        .map(mapper::toPrediction)
        .collect(Collectors.toList());

    List<Prediction> verifiedPredictions = allPredictions.stream()
        .filter(p -> p.getActualBalance() != null)
        .collect(Collectors.toList());

    AccuracyMetrics metrics = AccuracyMetrics.builder()
        .accountId(accountId)
        .predictions(allPredictions)
        .totalPredictions(allPredictions.size())
        .verifiedPredictions(verifiedPredictions.size())
        .build();

    if (!verifiedPredictions.isEmpty()) {
      // Calculate mean and median
      double[] errorPercents = verifiedPredictions.stream()
          .map(Prediction::getErrorPercentage)
          .filter(Objects::nonNull)
          .mapToDouble(Double::doubleValue)
          .sorted()
          .toArray();

      double mean = StatUtils.mean(errorPercents);
      double median = StatUtils.percentile(errorPercents, 50.0);

      metrics.setAverageErrorPercentage(mean);
      metrics.setMedianErrorPercentage(median);
    }

    return metrics;
  }

  /**
   * Verifies a single prediction by retrieving actual balance and calculating error.
   * Updates the prediction service with the verification results.
   *
   * @param prediction the prediction to verify
   * @return the updated prediction with actual balance, error percentage, and verification timestamp
   * @throws AccountNotFoundException if the account balance cannot be retrieved
   */
  protected Prediction verifyOnePrediction(Prediction prediction) {
    BalanceResponse balance = balancesApi.getBalance(prediction.getAccountId(), prediction.getPredictedFor());
    if (balance == null) {
      throw new AccountNotFoundException("Could not get balance");
    }

    BigDecimal predictedBalance = prediction.getPredictedBalance();
    BigDecimal actualBalance = balance.getBalance();

    double errorPercentage = calculateErrorPercentage(predictedBalance, actualBalance);

    log.info("Prediction verified: predicted={}, actual={}, error={}%",
        predictedBalance, actualBalance, errorPercentage);

    Prediction updatedPrediction = prediction.toBuilder()
        .actualBalance(actualBalance)
        .errorPercentage(errorPercentage)
        .verifiedAt(OffsetDateTime.now(ZoneOffset.UTC))
        .build();

    // TODO async update
    predictionsApi.updatePrediction(
        prediction.getAccountId(),
        prediction.getId(),
        mapper.toPredictionRequest(updatedPrediction)
    );

    return updatedPrediction;
  }

  /**
   * Calculates the percentage error between predicted and actual values.
   * Uses absolute percentage error formula: 100 * |predicted - actual| / |actual|
   * Special cases: returns 0 if values are equal, 100 if actual is zero.
   *
   * @param predicted the predicted balance
   * @param actual    the actual balance
   * @return the percentage error as a double value
   */
  protected double calculateErrorPercentage(BigDecimal predicted, BigDecimal actual) {
    if (actual.equals(predicted)) {
      return 0;
    } else if (actual.equals(BigDecimal.ZERO)) {
      return 100;
    }

    double errorAmount = predicted.subtract(actual).abs().doubleValue();
    return 100 * (errorAmount / actual.doubleValue());
  }
}