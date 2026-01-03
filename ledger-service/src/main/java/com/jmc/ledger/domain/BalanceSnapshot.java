package com.jmc.ledger.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

/**
 * Represents a balance calculation at a specific point in time
 */
@Data
@Builder
public class BalanceSnapshot {

  private UUID accountId;
  private OffsetDateTime asOf;
  private BigDecimal balance;
  private int transactionCount;
}