package com.jmc.prediction.algorithm.detector;

import static java.time.DayOfWeek.SATURDAY;
import static java.time.ZoneOffset.UTC;

import com.jmc.prediction.algorithm.model.DetectedPattern;
import com.jmc.prediction.algorithm.model.PatternFrequency;
import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.stat.StatUtils;
import org.apache.commons.math3.stat.descriptive.moment.StandardDeviation;
import org.springframework.stereotype.Component;

/**
 * Detects recurring transaction patterns in historical data for predictive analysis.
 * Analyzes transaction descriptions, amounts, and timing to identify patterns like
 * salary payments, rent, utilities, and other recurring transactions.
 * 
 * <p>Uses fuzzy string matching to group similar transactions and statistical analysis
 * to determine if they occur at regular intervals with consistent amounts.
 * 
 * <p>Pattern detection algorithm:
 * <ol>
 * <li>Groups transactions by similar descriptions using fuzzy matching</li>
 * <li>Analyzes timing intervals between transactions in each group</li>
 * <li>Checks for consistent amounts within acceptable tolerance</li>
 * <li>Calculates confidence scores based on interval and amount consistency</li>
 * </ol>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PatternDetector {

  private static final int MIN_OCCURRENCES = 3;        // Minimum occurrences to consider a pattern
  private static final double AMOUNT_TOLERANCE = 0.2;  // 20% variation allowed
  private static final int BLANK_WEEK_TOLERANCE = 2;   // ignore weekly pattern if more than 2 empty weeks

  private final FuzzyMatcher fuzzyMatcher;

  /**
   * Detects recurring patterns in a list of transactions.
   * Groups transactions by similar descriptions and analyzes timing and amount consistency
   * to identify recurring patterns like monthly salary or weekly grocery expenses.
   *
   * @param transactions the list of transactions to analyze for patterns
   * @return a list of detected patterns, each containing frequency, amounts, and confidence metrics
   */
  public List<DetectedPattern> detectPatterns(List<Transaction> transactions) {
    log.debug("Detecting patterns in {} transactions", transactions.size());

    Map<String, List<Transaction>> groups = groupBySimilarDescription(transactions);

    List<DetectedPattern> patterns = new ArrayList<>();

    for (Map.Entry<String, List<Transaction>> entry : groups.entrySet()) {
      String category = entry.getKey();
      List<Transaction> categoryTransactions = entry.getValue();

      // Need at least 3 occurrences to detect a pattern
      if (categoryTransactions.size() < MIN_OCCURRENCES) {
        continue;
      }

      DetectedPattern pattern = analyzeGroupByDays(category, categoryTransactions);
      if (pattern == null) {
        pattern = analyzeGroupByWeeks(category, categoryTransactions);
      }
      if (pattern != null) {
        patterns.add(pattern);
        log.info("Detected pattern: {} - {} occurrences every {} days - confidence {}",
            category, pattern.getOccurrences(), pattern.getPatternFrequency().getDays(), pattern.getConfidence());
      }
    }

    return patterns;
  }

  /**
   * Groups transactions by similar descriptions using fuzzy string matching.
   * Transactions with similar descriptions (after normalization) are grouped together
   * to identify potential recurring patterns.
   *
   * @param transactions the transactions to group
   * @return a map where keys are canonical descriptions and values are lists of similar transactions
   */
  protected Map<String, List<Transaction>> groupBySimilarDescription(List<Transaction> transactions) {
    Map<String, List<Transaction>> groups = new LinkedHashMap<>();

    for (Transaction transaction : transactions) {
      String description = transaction.getDescription();
      if (description == null || description.isEmpty()) {
        continue;
      }

      // Find existing group that matches
      String matchingCanonical = fuzzyMatcher.findMatchingPattern(description, groups.keySet());

      if (matchingCanonical != null) {
        groups.get(matchingCanonical).add(transaction);
      } else {
        String canonical = fuzzyMatcher.normalize(description);
        groups.computeIfAbsent(canonical, k -> new ArrayList<>()).add(transaction);
      }
    }

    return groups;
  }

  /**
   * Analyzes a group of transactions to detect daily/monthly patterns.
   * Calculates intervals between transactions and checks for consistency in both
   * timing and amounts. Returns a pattern if intervals are regular and amounts are consistent.
   *
   * @param group the canonical description representing this transaction group
   * @param transactions the transactions in this group, assumed to have similar descriptions
   * @return a detected pattern if one exists, null if no regular pattern is found
   */
  protected DetectedPattern analyzeGroupByDays(String group, List<Transaction> transactions) {
    List<Transaction> sorted = transactions.stream()
        .sorted(Comparator.comparing(Transaction::getTransactionTimestamp))
        .toList();

    // Calculate intervals between transactions
    List<Long> intervals = new ArrayList<>();
    for (int i = 1; i < sorted.size(); i++) {
      long days = Duration.between(
          sorted.get(i - 1).getTransactionTimestamp(),
          sorted.get(i).getTransactionTimestamp()
      ).toDays();
      intervals.add(days);
    }

    if (intervals.isEmpty()) {
      return null;
    }

    // Calculate interval statistics
    PatternStats intervalStats = calcPatternStats(intervals.stream().mapToDouble(x -> x).toArray());

    PatternFrequency patternFrequency = PatternFrequency.fromDays(intervalStats.getMean());
    if (patternFrequency == null) {
      return null;
    }

    // Calculate amount statistics
    double[] amounts = sorted.stream()
        .map(Transaction::getAmount)
        .mapToDouble(BigDecimal::doubleValue)
        .toArray();

    // Check if amounts are consistent enough
    PatternStats amountStats = calcPatternStats(amounts);
    if (amountStats.getRelativeStdDev() > AMOUNT_TOLERANCE) {
      log.debug("Category {} has inconsistent amounts (CV: {}), not treating as recurring",
          group, amountStats.getRelativeStdDev());
      return null;
    }

    // Calculate confidence based on interval consistency and amount consistency
    // Confidence for this pattern is always at least 50%, if we've got this far
    double intervalConfidence = Math.max(0.5, 1.0 - intervalStats.getRelativeStdDev());
    double amountConfidence = Math.max(0.5, 1.0 - amountStats.getRelativeStdDev());
    double overallConfidence = (intervalConfidence + amountConfidence) / 2.0;

    return DetectedPattern.builder()
        .canonicalDescription(group)
        .patternFrequency(patternFrequency)
        .averageAmount(BigDecimal.valueOf(amountStats.getMean()).setScale(2, RoundingMode.HALF_UP))
        .standardDeviation(BigDecimal.valueOf(amountStats.getStdDev()).setScale(2, RoundingMode.HALF_UP))
        .occurrences(sorted.size())
        .lastOccurrence(sorted.get(sorted.size() - 1).getTransactionTimestamp())
        .confidence(overallConfidence)
        .build();
  }

  /**
   * Analyzes a group of transactions to detect weekly patterns.
   * Groups transactions by week and checks if amounts are consistent across weeks.
   * More tolerant of timing variations than daily analysis.
   *
   * @param group the canonical description representing this transaction group
   * @param transactions the transactions in this group to analyze for weekly patterns
   * @return a detected weekly pattern if one exists, null if amounts are too inconsistent
   */
  @SuppressWarnings("PMD.AssignmentInOperand")
  protected DetectedPattern analyzeGroupByWeeks(String group, List<Transaction> transactions) {
    // Group transactions into weeks
    NavigableMap<OffsetDateTime, List<Transaction>> transactionsByWeek = transactions.stream()
        .collect(Collectors.groupingBy(t -> OffsetDateTime.ofInstant(t.getTransactionTimestamp(), UTC)
                .with(SATURDAY)
                .truncatedTo(ChronoUnit.DAYS),
            TreeMap::new,
            Collectors.toList()));

    // calculate total amount by week. Give up if we find blanks
    List<BigDecimal> weeklyTotals = new ArrayList<>();
    int emptyWeekCount = 0;
    OffsetDateTime firstTimestamp = transactionsByWeek.firstKey();
    OffsetDateTime lastTimestamp = transactionsByWeek.lastKey();

    for (OffsetDateTime week = firstTimestamp; !week.isAfter(lastTimestamp); week = week.plusWeeks(1)) {
      List<Transaction> weekOfTransactions = transactionsByWeek.get(week);
      if (weekOfTransactions == null || weekOfTransactions.isEmpty()) {
        log.debug("Empty week {} for group {}", week, group);
        weeklyTotals.add(BigDecimal.ZERO);
        if (emptyWeekCount++ > BLANK_WEEK_TOLERANCE) {
          return null;
        }
        continue;
      }
      weeklyTotals.add(weekOfTransactions
          .stream()
          .map(Transaction::getAmount)
          .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    if (weeklyTotals.isEmpty()) {
      return null;
    }

    // Check if amounts are consistent enough
    PatternStats weeklyTotalStats =
        calcPatternStats(weeklyTotals.stream().mapToDouble(BigDecimal::doubleValue).toArray());

    if (weeklyTotalStats.getRelativeStdDev() > AMOUNT_TOLERANCE) {
      log.debug("Category {} has inconsistent amounts (CV: {}), not treating as recurring",
          group, weeklyTotalStats.getRelativeStdDev());
      return null;  // Too much variance in amounts
    }

    // Calculate confidence based on amount consistency
    // Confidence for this pattern is always at least 50%
    double confidence = Math.max(0.5, 1.0 - weeklyTotalStats.getRelativeStdDev());

    return DetectedPattern.builder()
        .canonicalDescription(group)
        .patternFrequency(PatternFrequency.WEEKLY)
        .averageAmount(BigDecimal.valueOf(weeklyTotalStats.getMean()).setScale(2, RoundingMode.HALF_UP))
        .standardDeviation(BigDecimal.valueOf(weeklyTotalStats.getStdDev()).setScale(2, RoundingMode.HALF_UP))
        .occurrences(transactionsByWeek.size())
        .lastOccurrence(transactionsByWeek.lastKey().toInstant())
        .confidence(confidence)
        .build();
  }

  /**
   * Calculates statistical metrics for a set of values.
   * Computes mean, standard deviation, and relative standard deviation (coefficient of variation)
   * to assess consistency in amounts or timing intervals.
   *
   * @param values the array of values to analyze statistically
   * @return pattern statistics including mean, standard deviation, and relative standard deviation
   */
  protected PatternStats calcPatternStats(double... values) {
    double mean = StatUtils.mean(values);
    double stdDev = new StandardDeviation().evaluate(values);

    double relative = stdDev / Math.abs(mean);

    return new PatternStats(mean, stdDev, relative);
  }

  /**
   * Statistical metrics for pattern analysis.
   * Encapsulates mean, standard deviation, and relative standard deviation
   * used to assess consistency in transaction patterns.
   */
  @Value
  protected static class PatternStats {
    private final double mean;
    private final double stdDev;
    private final double relativeStdDev;
  }
}