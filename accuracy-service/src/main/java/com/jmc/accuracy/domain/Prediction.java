package com.jmc.accuracy.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/**
 * Pojo, not persisted.
 */
@Data
@Builder(toBuilder = true)
public class Prediction {
  private UUID id;
  private UUID accountId;
  private OffsetDateTime predictedFor;
  private OffsetDateTime predictedFrom;
  private BigDecimal predictedBalance;
  private BigDecimal predictedLow;
  private BigDecimal predictedHigh;
  private Double confidenceScore;
  private String predictionBasis;
  private BigDecimal actualBalance;
  private Double errorPercentage;
  private OffsetDateTime predictedAt;
  private OffsetDateTime verifiedAt;
}