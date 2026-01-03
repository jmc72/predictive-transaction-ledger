package com.jmc.gateway.delegate;

import com.jmc.rest.client.ledger.TransactionsApi;
import com.jmc.rest.model.TransactionRequest;
import com.jmc.rest.model.TransactionResponse;
import com.jmc.rest.server.gateway.TransactionsApiDelegate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionsApiDelegateImpl implements TransactionsApiDelegate {

  private final TransactionsApi ledgerTransactionsApi;

  @Override
  public ResponseEntity<TransactionResponse> addTransaction(
      UUID accountId,
      TransactionRequest transactionRequest) {

    log.info("Gateway: Adding transaction to account {}", accountId);

    TransactionResponse response = ledgerTransactionsApi.addTransaction(
        accountId,
        transactionRequest
    );

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @Override
  public ResponseEntity<List<TransactionResponse>> getTransactions(
      UUID accountId,
      OffsetDateTime start,
      OffsetDateTime end) {

    log.debug("Gateway: Getting transactions for account {}", accountId);

    List<TransactionResponse> transactions = ledgerTransactionsApi.getTransactions(
        accountId,
        start,
        end
    );

    return ResponseEntity.ok(transactions);
  }
}