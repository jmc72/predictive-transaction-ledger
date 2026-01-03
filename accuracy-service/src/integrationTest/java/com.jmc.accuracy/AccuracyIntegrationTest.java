package com.jmc.accuracy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jmc.rest.model.AccuracyResponse;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.model.PredictionResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Accuracy Verification Integration Tests")
class AccuracyIntegrationTest extends IntegrationTestBase {

  @Test
  @DisplayName("Should verify prediction and calculate error")
  void testVerifyPrediction() {
    UUID accountId = UUID.randomUUID();
    UUID predictionId = UUID.randomUUID();

    OffsetDateTime predictedFor = OffsetDateTime.now(ZoneOffset.UTC);
    BigDecimal predictedBalance = new BigDecimal("5500.00");
    BigDecimal actualBalance = new BigDecimal("5000.00");
    Double errorPercentage = 10.0;

    when(predictionsApi.getPredictions(accountId))
        .thenReturn(List.of(
            PredictionResponse.builder()
                .id(predictionId)
                .accountId(accountId)
                .predictedFor(predictedFor)
                .predictedBalance(predictedBalance)
                .predictedLow(new BigDecimal("4000.00"))
                .predictedHigh(new BigDecimal("6000.00"))
                .confidenceScore(0.85)
                .build()
        ));

    when(balancesApi.getBalance(accountId, predictedFor))
        .thenReturn(createBalanceResponse(accountId, actualBalance));

    List<PredictionResponse> response = accuracyApi.verifyPredictions(accountId, null);

    assertThat(response).extracting(PredictionResponse::getErrorPercentage).containsExactly(errorPercentage);

    verify(predictionsApi).updatePrediction(
        argThat(accountId::equals),
        argThat(predictionId::equals),
        argThat(req -> actualBalance.equals(req.getActualBalance())
            && errorPercentage.equals(req.getErrorPercentage()))
    );
  }

  @Test
  @DisplayName("Should verify multiple predictions at once")
  void testVerifyMultiplePredictions() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

    when(predictionsApi.getPredictions(accountId))
        .thenReturn(List.of(
            createPredictionResponse(accountId, now.minusDays(30), new BigDecimal("5000.00")),
            createPredictionResponse(accountId, now.minusDays(20), new BigDecimal("5200.00")),
            createPredictionResponse(accountId, now.minusDays(10), new BigDecimal("5400.00"))
        ));

    when(balancesApi.getBalance(eq(accountId), any()))
        .thenReturn(createBalanceResponse(accountId, new BigDecimal("5100.00")));

    List<PredictionResponse> response = accuracyApi.verifyPredictions(accountId, null);

    assertThat(response)
        .extracting(
            PredictionResponse::getActualBalance,
            PredictionResponse::getPredictedBalance
        ).containsExactlyInAnyOrder(
            tuple(new BigDecimal("5100.00"), new BigDecimal("5000.00")),
            tuple(new BigDecimal("5100.00"), new BigDecimal("5200.00")),
            tuple(new BigDecimal("5100.00"), new BigDecimal("5400.00"))
        );

    verify(predictionsApi, times(3)).updatePrediction(argThat(accountId::equals), any(), any());
  }

  @Test
  @DisplayName("Should handle predictions that are not yet verifiable (future date)")
  void testSkipFuturePredictions() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

    when(predictionsApi.getPredictions(accountId))
        .thenReturn(List.of(
            createPredictionResponse(accountId, now.minusDays(10), new BigDecimal("5000.00")),
            createPredictionResponse(accountId, now.plusDays(10), new BigDecimal("5500.00"))
        ));

    when(balancesApi.getBalance(eq(accountId), any()))
        .thenReturn(createBalanceResponse(accountId, new BigDecimal("5100.00")));

    List<PredictionResponse> response = accuracyApi.verifyPredictions(accountId, null);

    assertThat(response)
        .extracting(
            PredictionResponse::getActualBalance,
            PredictionResponse::getPredictedBalance
        ).containsExactly(
            tuple(new BigDecimal("5100.00"), new BigDecimal("5000.00"))
        );

    verify(predictionsApi, times(1)).updatePrediction(argThat(accountId::equals), any(), any());
  }

  @Test
  @DisplayName("Should handle account with no predictions")
  void testVerifyNoPredictions() {
    UUID accountId = UUID.randomUUID();

    when(predictionsApi.getPredictions(accountId))
        .thenReturn(List.of());

    List<PredictionResponse> response = accuracyApi.verifyPredictions(accountId, null);

    assertThat(response.size()).isZero();

    verify(balancesApi, never()).getBalance(any(), any());
  }

  @Test
  @DisplayName("Should calculate accuracy after verifications")
  void testCalculateAccuracyMetrics() {
    UUID accountId = UUID.randomUUID();
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

    when(predictionsApi.getPredictions(accountId))
        .thenReturn(List.of(
            createPredictionResponse(accountId, now.minusDays(30), new BigDecimal("5000.00")),
            createPredictionResponse(accountId, now.minusDays(20), new BigDecimal("5100.00")),
            createPredictionResponse(accountId, now.minusDays(10), new BigDecimal("5200.00"))
        ));

    when(balancesApi.getBalance(eq(accountId), eq(now.minusDays(30))))
        .thenReturn(createBalanceResponse(accountId, new BigDecimal("5050.00")));
    when(balancesApi.getBalance(eq(accountId), eq(now.minusDays(20))))
        .thenReturn(createBalanceResponse(accountId, new BigDecimal("5200.00")));
    when(balancesApi.getBalance(eq(accountId), eq(now.minusDays(10))))
        .thenReturn(createBalanceResponse(accountId, new BigDecimal("5150.00")));

    accuracyApi.verifyPredictions(accountId, null);

    AccuracyResponse metrics = accuracyApi.getPredictionAccuracy(accountId);

    assertThat(metrics.getAccountId()).isEqualTo(accountId);
    assertThat(metrics.getTotalPredictions()).isEqualTo(3);
  }

  @Test
  @DisplayName("Should return empty metrics")
  void testGetMetricsNoVerifications() {
    UUID accountId = UUID.randomUUID();

    AccuracyResponse metrics = accuracyApi.getPredictionAccuracy(accountId);

    assertThat(metrics.getAccountId()).isEqualTo(accountId);
    assertThat(metrics.getTotalPredictions()).isZero();
    assertThat(metrics.getVerifiedPredictions()).isZero();
    assertThat(metrics.getAverageErrorPercentage()).isNull();
    assertThat(metrics.getMedianErrorPercentage()).isNull();
  }

  private PredictionResponse createPredictionResponse(UUID accountId, OffsetDateTime predictedFor,
                                                      BigDecimal predictedBalance) {
    return PredictionResponse.builder()
        .id(UUID.randomUUID())
        .accountId(accountId)
        .predictedFor(predictedFor)
        .predictedBalance(predictedBalance)
        .predictedLow(predictedBalance.multiply(new BigDecimal("0.9")))
        .predictedHigh(predictedBalance.multiply(new BigDecimal("1.1")))
        .confidenceScore(0.85)
        .build();
  }

  private BalanceResponse createBalanceResponse(UUID accountId, BigDecimal amount) {
    return BalanceResponse.builder()
        .accountId(accountId)
        .balance(amount)
        .transactionCount(10)
        .asOf(OffsetDateTime.now())
        .build();
  }
}