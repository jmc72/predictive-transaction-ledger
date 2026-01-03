package com.jmc.prediction.algorithm.strategy;

import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.stat.regression.SimpleRegression;
import org.springframework.stereotype.Component;

/**
 * Implements trend-based balance prediction using linear regression analysis.
 * Analyzes the historical balance trajectory over time to identify linear trends
 * and projects them forward to predict future account balances.
 *
 * <p>Algorithm steps:
 * <ol>
 * <li>Sorts transactions chronologically to build running balance history</li>
 * <li>Performs linear regression with days as x-axis and cumulative balance as y-axis</li>
 * <li>Projects the trend line forward from current balance to prediction date</li>
 * <li>Calculates confidence based on R-squared value and data sample size</li>
 * </ol>
 *
 * <p>Confidence calculation considers both statistical fit (R²) and sample size,
 * with higher confidence for larger datasets and better linear fits.
 */
@Component
@Slf4j
public class RegressionStrategy implements PredictionStrategy {

  private static final int MIN_DATA_POINTS = 5;

  /**
   * Predicts future account balance using linear regression on transaction history.
   * Analyzes the trend in cumulative balance over time and projects it forward.
   *
   * @param transactions   historical transactions for trend analysis
   * @param currentBalance the current account balance as baseline
   * @param predictFor     the future date to predict balance for
   * @return prediction result with expected balance, confidence range, and regression statistics
   */
  @Override
  public PredictionResult predict(List<Transaction> transactions,
                                  BigDecimal currentBalance,
                                  Instant predictFor) {

    log.debug("Trend-based prediction for {} with {} transactions",
        predictFor, transactions.size());

    if (transactions.size() < MIN_DATA_POINTS) {
      return createDefaultPrediction(currentBalance);
    }

    // Sort transactions by timestamp
    List<Transaction> sorted = transactions.stream()
        .sorted(Comparator.comparing(Transaction::getTransactionTimestamp))
        .toList();

    RegressionStats regression = calcLinearRegression(sorted);

    // Calculate days from last transaction to prediction
    Instant lastTransaction = sorted.get(sorted.size() - 1).getTransactionTimestamp();
    long daysFromLast = Duration.between(lastTransaction, predictFor).toDays();

    // Project trend forward from current balance
    BigDecimal projectedChange = regression.getSlope().multiply(BigDecimal.valueOf(daysFromLast));
    BigDecimal lowChange = regression.getLowSlope().multiply(BigDecimal.valueOf(daysFromLast));
    BigDecimal highChange = regression.getHighSlope().multiply(BigDecimal.valueOf(daysFromLast));

    // confidence interval of 95%
    double confidence = (sorted.size() < 10) ? Math.min(0.6, regression.getRSquared() * 0.8) : Math.min(0.9,
        regression.getRSquared());

    String basis = String.format("Trend-based: Linear regression on %d data points (R²=%.2f, slope=%.2f/day)",
        sorted.size(), regression.getRSquared(), regression.getSlope());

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
   * @return "Linear Regression Based" strategy identifier
   */
  @Override
  public String getStrategyName() {
    return "Linear Regression Based";
  }

  /**
   * Creates a default prediction when insufficient data is available for regression analysis.
   * Returns the current balance with low confidence when fewer than minimum data points exist.
   *
   * @param currentBalance the current account balance to use as default prediction
   * @return prediction result with current balance and low confidence (0.2)
   */
  private PredictionResult createDefaultPrediction(BigDecimal currentBalance) {
    return PredictionResult.builder()
        .expectedBalance(currentBalance)
        .lowBalance(currentBalance)
        .highBalance(currentBalance)
        .confidence(0.2)
        .basis("Linear Regression: Insufficient data for analysis")
        .build();
  }

  /**
   * Performs linear regression analysis on chronologically sorted transactions.
   * Builds a running balance history and fits a linear trend line through the data points.
   *
   * <p>Regression model:
   * <ul>
   * <li>X-axis: Days elapsed since first transaction</li>
   * <li>Y-axis: Cumulative running balance at each transaction</li>
   * <li>Slope: Daily balance change rate (positive = growth, negative = decline)</li>
   * <li>R²: Goodness of fit (0.0 = no correlation, 1.0 = perfect linear fit)</li>
   * </ul>
   *
   * @param transactions list of transactions sorted chronologically for regression analysis
   * @return regression statistics including slope, confidence interval, and R-squared value
   */
  protected RegressionStats calcLinearRegression(List<Transaction> transactions) {
    int transactionCount = transactions.size();
    Instant firstTimestamp = transactions.get(0).getTransactionTimestamp();
    BigDecimal runningBalance = BigDecimal.ZERO;

    // Loop through sorted transactions, extracting running balance and days from first
    // Place these in a 2-dimensional array for SimpleRegression
    double[][] regressionData = new double[transactionCount][2];
    for (int i = 0; i < transactionCount; i++) {
      Transaction t = transactions.get(i);
      runningBalance = runningBalance.add(t.getAmount());
      double daysFromFirst = Duration.between(firstTimestamp, t.getTransactionTimestamp()).toDays();

      regressionData[i][0] = daysFromFirst;
      regressionData[i][1] = runningBalance.doubleValue();
    }

    SimpleRegression regression = new SimpleRegression();
    regression.addData(regressionData);

    return new RegressionStats(
        BigDecimal.valueOf(regression.getSlope()),
        BigDecimal.valueOf(regression.getSlope() - regression.getSlopeConfidenceInterval()),
        BigDecimal.valueOf(regression.getSlope() + regression.getSlopeConfidenceInterval()),
        regression.getRSquare()
    );
  }

  /**
   * Encapsulates linear regression results for balance trend analysis.
   * Contains the slope (daily change rate), confidence interval bounds, and goodness of fit.
   *
   * <p>The slope represents the average daily change in account balance based on historical trends.
   * Confidence intervals provide uncertainty bounds around the slope estimate.
   */
  @Value
  public static class RegressionStats {
    private final BigDecimal slope;
    private final BigDecimal lowSlope;
    private final BigDecimal highSlope;
    private final double rSquared;
  }
}