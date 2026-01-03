package com.jmc.ledger.mapper;

import com.jmc.ledger.domain.BalanceSnapshot;
import com.jmc.rest.model.BalanceResponse;
import org.springframework.stereotype.Component;

@Component
public class BalanceResponseMapper {

  public BalanceResponse toResponse(BalanceSnapshot balance) {
    return BalanceResponse.builder()
        .accountId(balance.getAccountId())
        .asOf(balance.getAsOf())
        .balance(balance.getBalance())
        .transactionCount(balance.getTransactionCount())
        .build();
  }
}