package com.jmc.prediction.algorithm.detector;

import static com.jmc.prediction.fixtures.TransactionFixtures.getRegularSmallShops;
import static com.jmc.prediction.fixtures.TransactionFixtures.getTransactions;
import static com.jmc.prediction.fixtures.TransactionFixtures.getWeeklyBigShop;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

import com.jmc.prediction.algorithm.detector.PatternDetector.PatternStats;
import com.jmc.prediction.algorithm.model.DetectedPattern;
import com.jmc.prediction.algorithm.model.PatternFrequency;
import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class PatternDetectorTest {
  private static final UUID ACCOUNT_ID = UUID.randomUUID();

  @Spy
  private FuzzyMatcher fuzzyMatcher;

  @InjectMocks
  private PatternDetector patternDetector;

  @Test
  void shouldGroupTransactions() {
    List<Transaction> transactions = getTransactions(ACCOUNT_ID);

    Map<String, List<Transaction>> groups = patternDetector.groupBySimilarDescription(transactions);

    assertThat(groups.keySet())
        .containsExactlyInAnyOrder("SAINSBURYS STORE", "PLUMBER", "SERVICE CAR",
            "CO OP KNOCKBREDA", "BIGCORP PAY", "LANDLORD CO");

  }

  @Test
  void shouldCalcStats() {
    double[] amounts = getWeeklyBigShop(ACCOUNT_ID, OffsetDateTime.now().minusMonths(6), 24).stream()
        .map(Transaction::getAmount)
        .mapToDouble(BigDecimal::doubleValue)
        .toArray();
    PatternStats stats = patternDetector.calcPatternStats(amounts);
    assertThat(stats.getMean()).isEqualTo(-415.0, offset(10.0));
    assertThat(stats.getStdDev()).isEqualTo(11.0, offset(1.0));
    assertThat(stats.getRelativeStdDev()).isEqualTo(0.027, offset(0.01));
  }

  @Test
  void shouldDetectMonthlyPattern() {
    // 6 monthly salary transactions
    List<Transaction> transactions = new ArrayList<>();
    Instant baseTime = Instant.now().minus(180, ChronoUnit.DAYS);

    for (int i = 0; i < 6; i++) {
      transactions.add(Transaction.builder()
          .accountId(ACCOUNT_ID)
          .transactionTimestamp(baseTime.plus(i * 30L, ChronoUnit.DAYS))
          .amount(new BigDecimal("3000.00"))
          .description(String.format("BIG Corp payment #%d", i))
          .build());
    }

    List<DetectedPattern> patterns = patternDetector.detectPatterns(transactions);

    assertThat(patterns).hasSize(1);
    DetectedPattern pattern = patterns.get(0);
    assertThat(pattern.getCanonicalDescription()).isEqualTo("BIG CORP PAYMENT");
    assertThat(pattern.getPatternFrequency()).isEqualTo(PatternFrequency.MONTHLY);
    assertThat(pattern.getAverageAmount()).isEqualByComparingTo("3000.00");
    assertThat(pattern.getConfidence()).isGreaterThan(0.7);
  }

  @Test
  void shouldDetectWeeklyPattern() {
    // 8 weekly grocery transactions
    List<Transaction> transactions = new ArrayList<>();
    Instant baseTime = Instant.now().minus(60, ChronoUnit.DAYS);

    for (int i = 0; i < 8; i++) {
      transactions.add(Transaction.builder()
          .accountId(ACCOUNT_ID)
          .transactionTimestamp(baseTime.plus(i * 7L, ChronoUnit.DAYS))
          .amount(new BigDecimal("-75.00"))
          .description(String.format("Tesco store #%d", i))
          .build());
    }

    List<DetectedPattern> patterns = patternDetector.detectPatterns(transactions);

    assertThat(patterns).hasSize(1);
    assertThat(patterns).extracting(DetectedPattern::getPatternFrequency).containsExactly(PatternFrequency.WEEKLY);
    assertThat(patterns).extracting(DetectedPattern::getCanonicalDescription).containsExactly("TESCO STORE");
  }

  @Test
  void shouldNotDetectPatternWithInsufficientOccurrences() {
    // Only 2 transactions
    List<Transaction> transactions = List.of(
        Transaction.builder()
            .accountId(ACCOUNT_ID)
            .transactionTimestamp(Instant.now().minus(60, ChronoUnit.DAYS))
            .amount(new BigDecimal("3000.00"))
            .description("BIG Corp payment #101")
            .build(),
        Transaction.builder()
            .accountId(ACCOUNT_ID)
            .transactionTimestamp(Instant.now().minus(30, ChronoUnit.DAYS))
            .amount(new BigDecimal("3000.00"))
            .description("BIG Corp payment #102")
            .build()
    );

    List<DetectedPattern> patterns = patternDetector.detectPatterns(transactions);

    assertThat(patterns).isEmpty();
  }

  @Test
  void shouldNotDetectPatternWithInconsistentAmounts() {
    // Highly variable amounts
    List<Transaction> transactions = new ArrayList<>();
    Instant baseTime = Instant.now().minus(150, ChronoUnit.DAYS);
    BigDecimal[] amounts = {
        new BigDecimal("100"),
        new BigDecimal("500"),
        new BigDecimal("150"),
        new BigDecimal("400"),
        new BigDecimal("200")
    };

    for (int i = 0; i < 5; i++) {
      transactions.add(Transaction.builder()
          .accountId(ACCOUNT_ID)
          .transactionTimestamp(baseTime.plus(i * 30L, ChronoUnit.DAYS))
          .amount(amounts[i])
          .description("Co-op Knockbreda")
          .build());
    }

    List<DetectedPattern> patterns = patternDetector.detectPatterns(transactions);

    assertThat(patterns).isEmpty();
  }

  @Test
  void shouldDetectMultiplePatterns() {
    List<Transaction> transactions = getTransactions(ACCOUNT_ID);

    List<DetectedPattern> patterns = patternDetector.detectPatterns(transactions);

    assertThat(patterns).hasSize(4);
    assertThat(patterns)
        .extracting(DetectedPattern::getCanonicalDescription)
        .containsExactlyInAnyOrder("SAINSBURYS STORE", "CO OP KNOCKBREDA", "BIGCORP PAY", "LANDLORD CO");
  }

  @Test
  void shouldDetectWeeklyAveragePatterns() {
    List<Transaction> transactions = getRegularSmallShops(ACCOUNT_ID, OffsetDateTime.now().minusMonths(6), 24);

    List<DetectedPattern> patterns = patternDetector.detectPatterns(transactions);

    assertThat(patterns)
        .extracting(DetectedPattern::getCanonicalDescription)
        .containsExactly("CO OP KNOCKBREDA");
    assertThat(patterns)
        .extracting(DetectedPattern::getPatternFrequency)
        .containsExactly(PatternFrequency.WEEKLY);
    assertThat(patterns)
        .extracting(DetectedPattern::getAverageAmount)
        .containsExactly(new BigDecimal("-205.00"));
  }
}