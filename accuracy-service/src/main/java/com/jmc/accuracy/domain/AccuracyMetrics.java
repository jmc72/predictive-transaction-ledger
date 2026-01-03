package com.jmc.accuracy.domain;

import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/**
 * Pojo, not persisted.
 */
@Data
@Builder
public class AccuracyMetrics {
  private UUID accountId;
  private Integer totalPredictions;
  private Integer verifiedPredictions;
  private Double averageErrorPercentage;
  private Double medianErrorPercentage;
  private List<Prediction> predictions;
}