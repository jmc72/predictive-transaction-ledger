package com.jmc.ledger.mapper;

import static java.time.ZoneOffset.UTC;

import com.jmc.ledger.domain.Transaction;
import com.jmc.rest.model.TransactionResponse;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class TransactionResponseMapper {

  public TransactionResponse toResponse(Transaction transaction) {
    return TransactionResponse.builder()
        .id(transaction.getId())
        .accountId(transaction.getAccount().getId())
        .transactionTimestamp(OffsetDateTime.ofInstant(transaction.getTransactionTimestamp(), UTC))
        .postedAt(OffsetDateTime.ofInstant(transaction.getPostedAt(), UTC))
        .amount(transaction.getAmount())
        .description(transaction.getDescription())
        .createdAt((OffsetDateTime.ofInstant(transaction.getCreatedAt(), UTC)))
        .build();
  }

  public List<TransactionResponse> toResponseList(List<Transaction> transactions) {
    return transactions.stream()
        .map(this::toResponse)
        .collect(Collectors.toList());
  }
}