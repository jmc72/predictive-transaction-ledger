package com.jmc.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.math3.stat.regression.SimpleRegression;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class StatsUtil {

  public static BigDecimal mean(List<BigDecimal> values) {
    if (values.isEmpty()) {
      return BigDecimal.ZERO;
    }

    BigDecimal sum = values.stream()
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    return sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
  }

  public static BigDecimal standardDeviation(List<BigDecimal> values) {
    if (values.size() < 2) {
      return BigDecimal.ZERO;
    }

    BigDecimal mean = mean(values);

    BigDecimal sumSquaredDiffs = values.stream()
        .map(v -> v.subtract(mean).pow(2))
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    BigDecimal variance = sumSquaredDiffs.divide(
        BigDecimal.valueOf(values.size() - 1), 4, RoundingMode.HALF_UP);

    return BigDecimal.valueOf(Math.sqrt(variance.doubleValue()));
  }

  /**
   * Perform linear regression on time series data
   * Returns [slope, intercept, r-squared]
   */
  public static double[] linearRegression(List<Instant> timestamps, List<BigDecimal> values) {
    if (timestamps.size() != values.size() || timestamps.isEmpty()) {
      return new double[]{0, 0, 0};
    }

    SimpleRegression regression = new SimpleRegression();

    // Convert to days from first timestamp
    Instant baseTime = timestamps.get(0);
    for (int i = 0; i < timestamps.size(); i++) {
      double days = Duration.between(baseTime, timestamps.get(i)).toDays();
      double value = values.get(i).doubleValue();
      regression.addData(days, value);
    }

    return new double[]{
        regression.getSlope(),
        regression.getIntercept(),
        regression.getRSquare()
    };
  }

  /**
   * Convert days between occurrences to confidence score
   * More consistent intervals = higher confidence
   */
  public static double intervalConsistencyScore(List<Long> daysBetweenOccurrences) {
    if (daysBetweenOccurrences.size() < 2) {
      return 0.5;
    }

    double mean = daysBetweenOccurrences.stream()
        .mapToDouble(Long::doubleValue)
        .average()
        .orElse(0);

    double variance = daysBetweenOccurrences.stream()
        .mapToDouble(d -> Math.pow(d - mean, 2))
        .average()
        .orElse(0);

    double coefficientOfVariation = Math.sqrt(variance) / mean;

    // Lower CV = more consistent = higher confidence
    // CV of 0.1 (10% variation) gives 0.9 confidence
    // CV of 0.5 (50% variation) gives 0.5 confidence
    return Math.max(0.3, Math.min(0.95, 1.0 - coefficientOfVariation));
  }
}