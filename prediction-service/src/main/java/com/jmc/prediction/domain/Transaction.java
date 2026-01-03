package com.jmc.prediction.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Pojo, not persisted.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {
  private UUID id;
  private UUID accountId;
  private Instant transactionTimestamp;
  private BigDecimal amount;
  private String description;
}