package com.jmc.prediction.algorithm.strategy;

import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface PredictionStrategy {

  /**
   * Predict future balance
   *
   * @param transactions   Historical transactions
   * @param currentBalance Current account balance
   * @param predictFor     Future timestamp to predict for
   * @return Prediction result with expected, low, high estimates and confidence
   */
  PredictionResult predict(List<Transaction> transactions,
                           BigDecimal currentBalance,
                           Instant predictFor);

  /**
   * Get strategy name for logging/display
   */
  String getStrategyName();
}