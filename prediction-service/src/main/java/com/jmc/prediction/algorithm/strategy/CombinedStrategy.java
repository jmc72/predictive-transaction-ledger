package com.jmc.prediction.algorithm.strategy;

import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.domain.Transaction;
import com.jmc.prediction.meters.Meters;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Implements hybrid prediction strategy combining pattern-based and regression-based approaches.
 * Leverages the strengths of both PatternStrategy and RegressionStrategy to provide
 * more robust and accurate balance predictions than either strategy alone.
 *
 * <p>This strategy intelligently combines predictions based on confidence levels:
 * <ul>
 * <li><strong>High confidence from both:</strong> Weighted merge based on individual confidence scores</li>
 * <li><strong>One high confidence:</strong> Uses the high-confidence prediction exclusively</li>
 * <li><strong>Both low confidence:</strong> Defaults to pattern-based prediction as fallback</li>
 * </ul>
 *
 * <p>Decision logic:
 * <ol>
 * <li>Executes both pattern and regression strategies in parallel with timing metrics</li>
 * <li>Evaluates confidence scores against threshold (0.4)</li>
 * <li>Selects optimal combination method based on confidence comparison</li>
 * <li>Returns merged prediction or single-strategy result as appropriate</li>
 * </ol>
 *
 * <p>This approach maximizes prediction accuracy by:
 * - Using pattern detection for regular recurring transactions
 * - Applying trend analysis for accounts with clear growth/decline patterns
 * - Combining both when account exhibits both recurring patterns and trends
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CombinedStrategy implements PredictionStrategy {

  private static final double CONFIDENCE_THRESHOLD = 0.4;

  private final PatternStrategy patternStrategy;
  private final RegressionStrategy regressionStrategy;
  private final Meters meters;

  /**
   * Predicts future account balance using a combination of pattern and regression analysis.
   * Executes both strategies and intelligently combines their results based on confidence levels.
   *
   * @param transactions   historical transactions for both pattern detection and trend analysis
   * @param currentBalance the current account balance as baseline for predictions
   * @param predictFor     the future date to predict balance for
   * @return optimally combined prediction result with highest confidence and accuracy
   */
  @Override
  public PredictionResult predict(List<Transaction> transactions,
                                  BigDecimal currentBalance,
                                  Instant predictFor) {

    log.debug("Combined prediction for {} with {} transactions",
        predictFor, transactions.size());

    // Get predictions from both strategies
    Function<PredictionStrategy, PredictionResult> predictionLamda
        = (strategy) -> strategy.predict(transactions, currentBalance, predictFor);
    PredictionResult patternResult = getTimedResult(patternStrategy, predictionLamda);
    PredictionResult regressionResult = getTimedResult(regressionStrategy, predictionLamda);

    // Weight strategies based on their confidence
    double patternWeight = patternResult.getConfidence();
    double regressionWeight = regressionResult.getConfidence();

    // If both have low confidence, use pattern-based
    if (patternWeight < CONFIDENCE_THRESHOLD && regressionWeight < CONFIDENCE_THRESHOLD) {
      log.debug("Both strategies have low confidence, using pattern-based");
      return patternResult;
    }

    // If only one has reasonable confidence, use it
    if (patternWeight < CONFIDENCE_THRESHOLD) {
      log.debug("Using regression-based strategy only");
      return regressionResult;
    }
    if (regressionWeight < CONFIDENCE_THRESHOLD) {
      log.debug("Using pattern-based strategy only");
      return patternResult;
    }

    // Both have reasonable confidence - merge them
    log.debug("Merging predictions: pattern (weight: {}) + regression (weight: {})",
        patternWeight, regressionWeight);

    return PredictionResult.merge(patternResult, patternWeight, regressionResult, regressionWeight);
  }

  /**
   * Executes a prediction strategy with performance timing metrics.
   * Wraps strategy execution in a timer for monitoring prediction performance.
   *
   * @param strategy the prediction strategy to execute
   * @param f        function that applies the strategy to generate predictions
   * @return prediction result from the strategy execution
   */
  private PredictionResult getTimedResult(PredictionStrategy strategy,
                                          Function<PredictionStrategy, PredictionResult> f) {
    return meters.predictionTimer(strategy.getStrategyName()).record(() -> f.apply(strategy));
  }

  /**
   * Returns the display name for this hybrid prediction strategy.
   *
   * @return "Combined" strategy identifier
   */
  @Override
  public String getStrategyName() {
    return "Combined";
  }
}