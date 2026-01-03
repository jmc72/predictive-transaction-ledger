package com.jmc.prediction.mapper;

import com.jmc.prediction.domain.BalancePrediction;
import com.jmc.prediction.domain.Transaction;
import com.jmc.rest.model.PredictionResponse;
import com.jmc.rest.model.TransactionResponse;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class PredictionMapper {

  public PredictionResponse toResponse(BalancePrediction prediction) {
    return PredictionResponse.builder()
        .id(prediction.getId())
        .accountId(prediction.getAccountId())
        .predictedFor(OffsetDateTime.ofInstant(prediction.getPredictedFor(), ZoneOffset.UTC))
        .predictedFrom(OffsetDateTime.ofInstant(prediction.getPredictedFrom(), ZoneOffset.UTC))
        .predictedBalance(prediction.getPredictedBalance())
        .predictedLow(prediction.getPredictedLow())
        .predictedHigh(prediction.getPredictedHigh())
        .confidenceScore(prediction.getConfidenceScore())
        .predictionBasis(prediction.getPredictionBasis())
        .actualBalance(prediction.getActualBalance())
        .errorPercentage(prediction.getErrorPercentage())
        .predictedAt(Optional.ofNullable(prediction.getPredictedAt())
            .map(t -> OffsetDateTime.ofInstant(t, ZoneOffset.UTC))
            .orElse(null))
        .verifiedAt(Optional.ofNullable(prediction.getVerifiedAt())
            .map(t -> OffsetDateTime.ofInstant(t, ZoneOffset.UTC))
            .orElse(null))
        .build();
  }

  public Transaction toTransaction(TransactionResponse response) {
    return Transaction.builder()
        .id(response.getId())
        .accountId(response.getAccountId())
        .transactionTimestamp(response.getTransactionTimestamp().toInstant())
        .amount(response.getAmount())
        .description(response.getDescription())
        .build();
  }
}