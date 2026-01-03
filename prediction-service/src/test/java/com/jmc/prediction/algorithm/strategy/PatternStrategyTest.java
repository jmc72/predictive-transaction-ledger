package com.jmc.prediction.algorithm.strategy;

import static com.jmc.prediction.fixtures.TransactionFixtures.getTransactions;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class PatternStrategyTest {

  @Autowired
  private PatternStrategy strategy;

  private List<Transaction> transactions;

  @BeforeEach
  void setup() {
    transactions = getTransactions();
  }

  @Test
  void shouldPredictBalance() {
    PredictionResult result = strategy.predict(
        transactions,
        new BigDecimal("2000.00"),
        OffsetDateTime.now().plusMonths(2).toInstant()
    );
    assertThat(result.getExpectedBalance().setScale(2, RoundingMode.HALF_UP))
        .isEqualTo(new BigDecimal("-460.00"));
    assertThat(result.getLowBalance().setScale(2, RoundingMode.HALF_UP))
        .isEqualTo(new BigDecimal("-718.16"));
    assertThat(result.getHighBalance().setScale(2, RoundingMode.HALF_UP))
        .isEqualTo(new BigDecimal("-201.84"));
    assertThat(result.getConfidence()).isEqualTo(0.96, offset(0.01));
  }
}
