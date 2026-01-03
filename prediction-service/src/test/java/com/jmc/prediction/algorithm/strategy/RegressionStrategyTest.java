package com.jmc.prediction.algorithm.strategy;

import static com.jmc.prediction.fixtures.TransactionFixtures.getTransactions;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;

import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.algorithm.strategy.RegressionStrategy.RegressionStats;
import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
public class RegressionStrategyTest {

  private static final UUID ACCOUNT_ID = UUID.randomUUID();

  @InjectMocks
  RegressionStrategy strategy;

  private List<Transaction> transactions;

  @BeforeEach
  void setup() {
    transactions = getTransactions();
  }

  @Test
  void shouldCalcLinearRegression() {
    RegressionStats stats = strategy.calcLinearRegression(transactions);
    assertThat(stats.getSlope()).isCloseTo(new BigDecimal("-25.00"),
        withPercentage(50));
    assertThat(stats.getRSquared()).isCloseTo(0.1, withPercentage(50));
  }

  @Test
  void shouldPredictBalance() {
    PredictionResult result = strategy.predict(
        transactions,
        new BigDecimal("1000.00"),
        OffsetDateTime.now().plusMonths(2).toInstant()
    );
    assertThat(result.getExpectedBalance().setScale(2, RoundingMode.HALF_UP))
        .isCloseTo(new BigDecimal("-300.00"), Offset.offset(new BigDecimal("200.00")));
    assertThat(result.getLowBalance().setScale(2, RoundingMode.HALF_UP))
        .isCloseTo(new BigDecimal("-500.00"), Offset.offset(new BigDecimal("200.00")));
    assertThat(result.getHighBalance().setScale(2, RoundingMode.HALF_UP))
        .isCloseTo(new BigDecimal("00.00"), Offset.offset(new BigDecimal("200.00")));
    assertThat(result.getConfidence()).isCloseTo(0.5, withPercentage(50));
  }
}
