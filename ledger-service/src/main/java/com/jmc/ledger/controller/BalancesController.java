package com.jmc.ledger.controller;

import com.jmc.ledger.domain.BalanceSnapshot;
import com.jmc.ledger.mapper.BalanceResponseMapper;
import com.jmc.ledger.service.BalanceService;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.server.ledger.BalancesApi;
import io.micrometer.core.annotation.Timed;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
@Timed
public class BalancesController implements BalancesApi {

  private final BalanceService balanceService;
  private final BalanceResponseMapper balanceResponseMapper;

  @Override
  public ResponseEntity<BalanceResponse> getBalance(UUID accountId, OffsetDateTime asOf) {
    log.debug("Getting balance for account {} as of {}", accountId, asOf);
    BalanceSnapshot balance = balanceService.getBalance(accountId, asOf);
    return ResponseEntity.ok(balanceResponseMapper.toResponse(balance));
  }
}