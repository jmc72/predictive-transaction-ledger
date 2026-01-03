package com.jmc.ledger.controller;

import com.jmc.ledger.domain.Transaction;
import com.jmc.ledger.mapper.TransactionResponseMapper;
import com.jmc.ledger.service.TransactionService;
import com.jmc.rest.model.TransactionRequest;
import com.jmc.rest.model.TransactionResponse;
import com.jmc.rest.server.ledger.TransactionsApi;
import io.micrometer.core.annotation.Timed;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
@Timed
public class TransactionsController implements TransactionsApi {

  private final TransactionService transactionService;
  private final TransactionResponseMapper mapper;

  @Override
  public ResponseEntity<TransactionResponse> addTransaction(UUID accountId, TransactionRequest transactionRequest) {
    log.info("Adding transaction to account {}: amount={}", accountId, transactionRequest.getAmount());
    Transaction transaction = transactionService.addTransaction(accountId, transactionRequest);
    return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(transaction));
  }

  @Override
  public ResponseEntity<List<TransactionResponse>> getTransactions(UUID accountId, OffsetDateTime start,
                                                                   OffsetDateTime end) {
    log.debug("Getting transactions for account: {}", accountId);
    List<Transaction> transactions = transactionService.getTransactions(accountId, start, end);
    return ResponseEntity.ok(mapper.toResponseList(transactions));
  }
}