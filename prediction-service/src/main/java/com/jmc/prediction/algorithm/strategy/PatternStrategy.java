package com.jmc.prediction.algorithm.strategy;

import com.jmc.prediction.algorithm.detector.PatternDetector;
import com.jmc.prediction.algorithm.model.DetectedPattern;
import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Implements pattern-based balance prediction using recurring transaction detection.
 * Analyzes historical transactions to identify recurring patterns (like salary, rent, utilities)
 * and projects their future impact on account balance.
 *
 * <p>This strategy excels at predicting balances for accounts with regular, predictable
 * transaction patterns. It uses the PatternDetector to identify recurring transactions
 * and calculates how many times each pattern will likely occur in the prediction period.
 *
 * <p>Algorithm steps:
 * <ol>
 * <li>Detects recurring patterns in transaction history using fuzzy matching</li>
 * <li>For each pattern, calculates expected occurrences until prediction date</li>
 * <li>Projects total balance change based on pattern frequencies and amounts</li>
 * <li>Calculates confidence range using pattern standard deviations</li>
 * <li>Averages confidence across all detected patterns</li>
 * </ol>
 *
 * <p>Most effective for accounts with consistent recurring transactions like:
 * monthly salary deposits, weekly grocery shopping, quarterly tax payments.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PatternStrategy implements PredictionStrategy {

  private final PatternDetector patternDetector;

  /**
   * Predicts future account balance based on detected recurring transaction patterns.
   * Identifies patterns in historical data and projects their future impact.
   *
   * @param transactions   historical transactions to analyze for recurring patterns
   * @param currentBalance the current account balance as baseline for projection
   * @param predictFor     the future date to predict balance for
   * @return prediction result with balance projection based on pattern recurrence
   */
  @Override
  public PredictionResult predict(List<Transaction> transactions,
                                  BigDecimal currentBalance,
                                  Instant predictFor) {

    log.debug("Pattern-based prediction for {} with {} transactions",
        predictFor, transactions.size());

    if (transactions.isEmpty()) {
      return createDefaultPrediction(currentBalance);
    }

    // Detect patterns
    List<DetectedPattern> patterns = patternDetector.detectPatterns(transactions);

    if (patterns.isEmpty()) {
      log.debug("No patterns detected, returning current balance");
      return createDefaultPrediction(currentBalance);
    }

    // Calculate days until prediction
    Instant now = Instant.now();
    long daysUntilPrediction = Duration.between(now, predictFor).toDays();

    // Project each pattern forward
    BigDecimal projectedChange = BigDecimal.ZERO;
    BigDecimal lowChange = BigDecimal.ZERO;
    BigDecimal highChange = BigDecimal.ZERO;

    double totalConfidence = 0.0;

    for (DetectedPattern pattern : patterns) {
      long daysBetween = pattern.getPatternFrequency().getDays();

      // Calculate expected number of occurrences
      long expectedOccurrences = daysUntilPrediction / daysBetween;

      // Expected change
      BigDecimal patternChange = pattern.getAverageAmount()
          .multiply(BigDecimal.valueOf(expectedOccurrences));

      // Range based on standard deviation
      BigDecimal lowPatternChange = pattern.getAverageAmount()
          .subtract(pattern.getStandardDeviation())
          .multiply(BigDecimal.valueOf(expectedOccurrences));

      BigDecimal highPatternChange = pattern.getAverageAmount()
          .add(pattern.getStandardDeviation())
          .multiply(BigDecimal.valueOf(expectedOccurrences));

      projectedChange = projectedChange.add(patternChange);
      lowChange = lowChange.add(lowPatternChange);
      highChange = highChange.add(highPatternChange);

      totalConfidence += pattern.getConfidence();

      log.debug("Pattern {}: {} occurrences expected, change: {}",
          pattern.getCanonicalDescription(), expectedOccurrences, patternChange);
    }

    // Average confidence across patterns
    double confidence = totalConfidence / patterns.size();

    String basis = String.format("Pattern-based: %d recurring patterns detected (%d transactions analyzed)",
        patterns.size(), transactions.size());

    return PredictionResult.builder()
        .expectedBalance(currentBalance.add(projectedChange))
        .lowBalance(currentBalance.add(lowChange))
        .highBalance(currentBalance.add(highChange))
        .confidence(confidence)
        .basis(basis)
        .build();
  }

  /**
   * Returns the display name for this prediction strategy.
   *
   * @return "Pattern Based" strategy identifier
   */
  @Override
  public String getStrategyName() {
    return "Pattern Based";
  }

  /**
   * Creates a default prediction when no patterns are detected or insufficient data exists.
   * Returns the current balance with moderate confidence when pattern detection fails.
   *
   * @param currentBalance the current account balance to use as default prediction
   * @return prediction result with current balance and moderate confidence (0.3)
   */
  private PredictionResult createDefaultPrediction(BigDecimal currentBalance) {
    return PredictionResult.builder()
        .expectedBalance(currentBalance)
        .lowBalance(currentBalance)
        .highBalance(currentBalance)
        .confidence(0.3)
        .basis("Pattern: Insufficient data for prediction")
        .build();
  }
}