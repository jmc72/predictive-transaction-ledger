package com.jmc.prediction.algorithm.model;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetectedPattern {
  private String canonicalDescription;
  private PatternFrequency patternFrequency;
  private BigDecimal averageAmount;
  private BigDecimal standardDeviation;
  private Integer occurrences;
  private Instant lastOccurrence;
  private Double confidence;
}