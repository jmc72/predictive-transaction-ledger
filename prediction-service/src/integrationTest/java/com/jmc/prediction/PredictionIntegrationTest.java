package com.jmc.prediction;

import static com.jmc.prediction.fixtures.TransactionFixtures.getPayAndRent;
import static com.jmc.prediction.fixtures.TransactionFixtures.getTransactions;
import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jmc.prediction.domain.Transaction;
import com.jmc.prediction.repository.BalancePredictionRepository;
import com.jmc.rest.model.AccountResponse;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.model.PredictionResponse;
import com.jmc.rest.model.TransactionResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("Prediction API Integration Tests")
class PredictionIntegrationTest extends IntegrationTestBase {

  @Autowired
  private BalancePredictionRepository predictionRepository;

  @AfterEach
  void cleanUp() {
    predictionRepository.deleteAll();
  }

  @Test
  @DisplayName("Should predict balance with pattern based strategy")
  void testPredictBalanceWithMonthlyPattern() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    OffsetDateTime predictFor = now.plusDays(30);

    when(balancesApi.getBalance(accountId, null))
        .thenReturn(BalanceResponse.builder()
            .accountId(accountId)
            .balance(new BigDecimal("5000.00"))
            .transactionCount(10)
            .asOf(now)
            .build());

    when(transactionsApi.getTransactions(eq(accountId), any(), any()))
        .thenReturn(getPayAndRent(accountId, now.minusMonths(6), 6).stream().map(this::toResponse).collect(Collectors.toList()));

    PredictionResponse prediction = predictionsApi.predictBalance(accountId, predictFor, null);

    assertThat(prediction.getAccountId()).isEqualTo(accountId);
    assertThat(prediction.getPredictedFor()).isEqualTo(predictFor);
    assertThat(prediction.getPredictedBalance()).isNotNull();
    assertThat(prediction.getConfidenceScore()).isGreaterThan(0.0);
    assertThat(prediction.getPredictionBasis()).contains("recurring patterns detected");

    assertThat(prediction.getPredictedLow()).isLessThan(prediction.getPredictedBalance());
    assertThat(prediction.getPredictedHigh()).isGreaterThan(prediction.getPredictedBalance());

    verify(balancesApi).getBalance(accountId, null);
    verify(transactionsApi).getTransactions(eq(accountId), any(), any());
  }

  @Test
  @DisplayName("Should detect and use recurring expense patterns")
  void testPredictWithRecurringExpenses() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    OffsetDateTime predictFor = now.plusMonths(1);

    when(balancesApi.getBalance(accountId, null))
        .thenReturn(BalanceResponse.builder()
            .accountId(accountId)
            .balance(new BigDecimal("10000.00"))
            .transactionCount(20)
            .asOf(now)
            .build());

    when(transactionsApi.getTransactions(eq(accountId), any(), any()))
        .thenReturn(getTransactions().stream().map(this::toResponse).collect(Collectors.toList()));

    PredictionResponse prediction = predictionsApi.predictBalance(accountId, predictFor, null);

    assertThat(prediction.getPredictedBalance())
        .isLessThan(new BigDecimal("20000.00"));
    assertThat(prediction.getConfidenceScore()).isGreaterThan(0.5);
  }

  @Test
  @DisplayName("Should handle account with no transaction history")
  void testPredictWithNoHistory() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime predictFor = OffsetDateTime.now(ZoneOffset.UTC).plusDays(30);

    when(balancesApi.getBalance(accountId, null))
        .thenReturn(BalanceResponse.builder()
            .accountId(accountId)
            .balance(BigDecimal.ZERO)
            .transactionCount(0)
            .asOf(OffsetDateTime.now(ZoneOffset.UTC))
            .build());

    when(transactionsApi.getTransactions(eq(accountId), any(), any()))
        .thenReturn(List.of());

    PredictionResponse prediction = predictionsApi.predictBalance(accountId, predictFor, null);

    assertThat(prediction.getPredictedBalance()).isNotNull();
    assertThat(prediction.getConfidenceScore()).isLessThan(0.5);
  }

  @Test
  @DisplayName("Should get all predictions for an account")
  void testGetPredictions() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

    when(accountsApi.getAccount(accountId)).thenReturn(AccountResponse.builder().build());

    when(balancesApi.getBalance(accountId, null))
        .thenReturn(BalanceResponse.builder()
            .accountId(accountId)
            .balance(new BigDecimal("5000.00"))
            .transactionCount(5)
            .asOf(now)
            .build());

    when(transactionsApi.getTransactions(eq(accountId), any(), any()))
        .thenReturn(getPayAndRent(accountId, now.minusMonths(6), 6).stream()
            .map(this::toResponse)
            .collect(Collectors.toList()));

    predictionsApi.predictBalance(accountId, now.plusDays(30), null);
    predictionsApi.predictBalance(accountId, now.plusDays(60), null);
    predictionsApi.predictBalance(accountId, now.plusDays(90), null);

    List<PredictionResponse> predictions = predictionsApi.getPredictions(accountId);

    assertThat(predictions).hasSize(3);
    assertThat(predictions).allMatch(p -> p.getAccountId().equals(accountId));
    assertThat(predictions).allMatch(p -> p.getPredictedBalance() != null);
  }

  @Test
  @DisplayName("Should return empty list for account with no predictions")
  void testGetPredictionsEmpty() {
    UUID accountId = UUID.randomUUID();

    when(balancesApi.getBalance(accountId, null)).thenReturn(BalanceResponse.builder().build());

    List<PredictionResponse> predictions = predictionsApi.getPredictions(accountId);

    assertThat(predictions).isEmpty();
  }

  @Test
  @DisplayName("Should get one prediction")
  void testGetOnePrediction() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

    when(accountsApi.getAccount(accountId)).thenReturn(AccountResponse.builder().build());

    when(balancesApi.getBalance(accountId, null))
        .thenReturn(BalanceResponse.builder()
            .accountId(accountId)
            .balance(new BigDecimal("5000.00"))
            .transactionCount(5)
            .asOf(now)
            .build());

    when(transactionsApi.getTransactions(eq(accountId), any(), any()))
        .thenReturn(getPayAndRent(accountId, now.minusMonths(6), 6).stream()
            .map(this::toResponse)
            .collect(Collectors.toList()));

    PredictionResponse savedPrediction = predictionsApi.predictBalance(accountId, now.plusMonths(1), null);

    PredictionResponse predictionFromService = predictionsApi.getPrediction(accountId, savedPrediction.getId());

    assertThat(predictionFromService.getAccountId()).isEqualTo(accountId);
    assertThat(predictionFromService.getPredictedBalance()).isGreaterThan(new BigDecimal("7000.00"));
  }

  public TransactionResponse toResponse(Transaction transaction) {
    return TransactionResponse.builder()
        .id(transaction.getId())
        .accountId(transaction.getAccountId())
        .transactionTimestamp(OffsetDateTime.ofInstant(transaction.getTransactionTimestamp(), UTC))
        .amount(transaction.getAmount())
        .description(transaction.getDescription())
        .build();
  }
}