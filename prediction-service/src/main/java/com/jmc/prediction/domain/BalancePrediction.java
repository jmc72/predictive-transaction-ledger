package com.jmc.prediction.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Stores predictions for accuracy tracking
 */
@Entity
@Table(name = "balance_predictions")
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class BalancePrediction {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "account_id", nullable = false)
  private UUID accountId;

  @Column(name = "predicted_for", nullable = false)
  private Instant predictedFor;

  @Column(name = "predicted_from", nullable = false)
  private Instant predictedFrom;

  @Column(name = "predicted_balance", nullable = false, precision = 19, scale = 2)
  private BigDecimal predictedBalance;

  @Column(name = "predicted_low", precision = 19, scale = 2)
  private BigDecimal predictedLow;

  @Column(name = "predicted_high", precision = 19, scale = 2)
  private BigDecimal predictedHigh;

  @Column(name = "confidence_score")
  private Double confidenceScore;

  @Column(name = "prediction_basis", length = 500)
  private String predictionBasis;

  @Column(name = "actual_balance", precision = 19, scale = 2)
  private BigDecimal actualBalance;

  @Column(name = "error_percentage")
  private Double errorPercentage;

  @Column(name = "predicted_at", nullable = false)
  private Instant predictedAt;

  @Column(name = "verified_at")
  private Instant verifiedAt;

  @PrePersist
  protected void onCreate() {
    predictedAt = Instant.now();
  }
}