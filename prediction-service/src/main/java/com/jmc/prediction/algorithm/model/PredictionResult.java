package com.jmc.prediction.algorithm.model;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResult {

  private BigDecimal expectedBalance;
  private BigDecimal lowBalance;
  private BigDecimal highBalance;
  private Double confidence;
  private String basis;

  /**
   * Merge two prediction results with weighted average
   */
  public static PredictionResult merge(PredictionResult r1, double weight1in,
                                       PredictionResult r2, double weight2in) {

    double totalWeight = weight1in + weight2in;
    double weight1 = weight1in / totalWeight;
    double weight2 = weight2in / totalWeight;

    BigDecimal expectedBalance = weightedAverage(r1.expectedBalance, weight1, r2.expectedBalance, weight2);
    BigDecimal lowBalance = weightedAverage(r1.lowBalance, weight1, r2.lowBalance, weight2);
    BigDecimal highBalance = weightedAverage(r1.highBalance, weight1, r2.highBalance, weight2);
    Double confidence = r1.confidence * weight1 + r2.confidence * weight2;

    String basis = String.format("Combined: %s (%.0f%%) + %s (%.0f%%)",
        r1.basis, weight1 * 100, r2.basis, weight2 * 100);

    return PredictionResult.builder()
        .expectedBalance(expectedBalance)
        .lowBalance(lowBalance)
        .highBalance(highBalance)
        .confidence(confidence)
        .basis(basis)
        .build();
  }

  private static BigDecimal weightedAverage(BigDecimal v1, double w1, BigDecimal v2, double w2) {
    return v1.multiply(BigDecimal.valueOf(w1))
        .add(v2.multiply(BigDecimal.valueOf(w2)));
  }
}