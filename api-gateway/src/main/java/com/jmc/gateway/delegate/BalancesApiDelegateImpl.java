package com.jmc.gateway.delegate;

import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.server.gateway.BalancesApiDelegate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BalancesApiDelegateImpl implements BalancesApiDelegate {

  private final BalancesApi ledgerBalancesApi;

  @Override
  public ResponseEntity<BalanceResponse> getBalance(
      UUID accountId,
      OffsetDateTime asOf) {

    log.debug("Gateway: Getting balance for account {} as of {}", accountId, asOf);

    BalanceResponse balance = ledgerBalancesApi.getBalance(accountId, asOf);
    return ResponseEntity.ok(balance);
  }
}