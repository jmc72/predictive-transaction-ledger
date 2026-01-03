package com.jmc.accuracy.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.withPrecision;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jmc.accuracy.domain.AccuracyMetrics;
import com.jmc.accuracy.domain.Prediction;
import com.jmc.accuracy.mapper.AccuracyMapper;
import com.jmc.common.exception.PredictionNotFoundException;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.prediction.PredictionsApi;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.model.PredictionResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class AccuracyServiceTest {

  @Mock
  private BalancesApi balancesApi;

  @Mock
  private PredictionsApi predictionsApi;

  @Spy
  private AccuracyMapper mapper;

  @InjectMocks
  private AccuracyService accuracyService;

  private UUID testAccountId;

  @BeforeEach
  void setUp() {
    testAccountId = UUID.randomUUID();
    ReflectionTestUtils.setField(accuracyService, "predictionTestMode", true);
  }

  @Test
  void shouldHandleEmptyPredictions() {
    when(predictionsApi.getPredictions(testAccountId)).thenReturn(Collections.emptyList());

    List<Prediction> result = accuracyService.verifyDuePredictions(testAccountId);

    assertThat(result).isNotNull();
    assertThat(result).isEmpty();

    verify(predictionsApi).getPredictions(testAccountId);
  }

  @Test
  void shouldReturnBasicAccuracyMetrics() {
    PredictionResponse prediction = mapper.toPredictionResponse(createTestPrediction());
    when(predictionsApi.getPredictions(testAccountId)).thenReturn(Collections.singletonList(prediction));

    AccuracyMetrics result = accuracyService.getAccuracyMetrics(testAccountId);

    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getTotalPredictions()).isEqualTo(1);
    assertThat(result.getVerifiedPredictions()).isEqualTo(0);
    assertThat(result.getAverageErrorPercentage()).isNull();
    assertThat(result.getMedianErrorPercentage()).isNull();
    assertThat(result.getPredictions()).hasSize(1);
  }

  @Test
  void shouldCalculateErrorMetrics() {
    PredictionResponse verified1 = createVerifiedPredictionResponse(5.0);
    PredictionResponse verified2 = createVerifiedPredictionResponse(15.0);
    PredictionResponse verified3 = createVerifiedPredictionResponse(10.0);

    when(predictionsApi.getPredictions(testAccountId)).thenReturn(Arrays.asList(verified1, verified2, verified3));

    AccuracyMetrics result = accuracyService.getAccuracyMetrics(testAccountId);

    assertThat(result.getTotalPredictions()).isEqualTo(3);
    assertThat(result.getVerifiedPredictions()).isEqualTo(3);
    assertThat(result.getAverageErrorPercentage()).isEqualTo(10.0, withPrecision(2d));
    assertThat(result.getMedianErrorPercentage()).isEqualTo(10.0, withPrecision(2d));
  }

  @Test
  void shouldVerifyById() {
    PredictionResponse prediction = mapper.toPredictionResponse(createTestPrediction());
    UUID predictionId = prediction.getId();

    BalanceResponse actualBalance = BalanceResponse.builder()
        .balance(new BigDecimal("950.00"))
        .build();

    when(predictionsApi.getPrediction(testAccountId, predictionId)).thenReturn(prediction);
    when(balancesApi.getBalance(eq(testAccountId), any(OffsetDateTime.class))).thenReturn(actualBalance);

    Prediction result = accuracyService.verifyPredictionById(testAccountId, predictionId);

    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getActualBalance()).isEqualTo(new BigDecimal("950.00"));
    assertThat(result.getErrorPercentage()).isNotNull();

    verify(predictionsApi).getPrediction(testAccountId, predictionId);
    verify(balancesApi).getBalance(eq(testAccountId), any(OffsetDateTime.class));
  }

  @Test
  void shouldThrowWhenPredictionNotFound() {
    UUID predictionId = UUID.randomUUID();
    when(predictionsApi.getPrediction(testAccountId, predictionId)).thenReturn(null);

    assertThatThrownBy(() -> accuracyService.verifyPredictionById(testAccountId, predictionId))
        .isInstanceOf(PredictionNotFoundException.class)
        .hasMessageContaining("Prediction " + predictionId + " not found");
  }

  @Test
  void shouldVerifyDuePredictions() {
    OffsetDateTime pastDate = OffsetDateTime.now().minusDays(2);
    OffsetDateTime futureDate = OffsetDateTime.now().plusDays(1);

    PredictionResponse duePrediction = mapper.toPredictionResponse(createTestPrediction());
    duePrediction.setPredictedFor(pastDate);
    duePrediction.setActualBalance(null); // Not verified

    PredictionResponse futurePrediction = mapper.toPredictionResponse(createTestPrediction());
    futurePrediction.setPredictedFor(futureDate);

    when(predictionsApi.getPredictions(testAccountId)).thenReturn(Arrays.asList(duePrediction, futurePrediction));

    BalanceResponse actualBalance = BalanceResponse.builder()
        .balance(new BigDecimal("950.00"))
        .build();
    when(balancesApi.getBalance(eq(testAccountId), any(OffsetDateTime.class)))
        .thenReturn(actualBalance);

    List<Prediction> result = accuracyService.verifyDuePredictions(testAccountId);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getActualBalance()).isEqualTo(new BigDecimal("950.00"));

    verify(predictionsApi).getPredictions(testAccountId);
    verify(balancesApi).getBalance(eq(testAccountId), any(OffsetDateTime.class));
  }

  @Test
  void shouldCalculateErrorPercentageCorrectly() {
    OffsetDateTime predictedFor = OffsetDateTime.now().minusDays(1);
    Prediction prediction = createTestPrediction();
    prediction.setPredictedFor(predictedFor);
    prediction.setPredictedBalance(new BigDecimal("1000.00"));

    BalanceResponse actualBalance = BalanceResponse.builder()
        .balance(new BigDecimal("900.00"))
        .build();

    when(balancesApi.getBalance(eq(testAccountId), any(OffsetDateTime.class)))
        .thenReturn(actualBalance);

    Prediction verifiedResult = accuracyService.verifyOnePrediction(prediction);

    assertThat(verifiedResult.getActualBalance()).isEqualTo(new BigDecimal("900.00"));
    assertThat(verifiedResult.getErrorPercentage()).isEqualTo(11.11, withPrecision(2d));
  }

  @Test
  void shouldHandleZeroActualBalance() {
    BalanceResponse actualBalance = BalanceResponse.builder()
        .balance(BigDecimal.ZERO)
        .build();

    when(balancesApi.getBalance(eq(testAccountId), any(OffsetDateTime.class)))
        .thenReturn(actualBalance);

    Prediction result = accuracyService.verifyOnePrediction(createTestPrediction());

    assertThat(result.getErrorPercentage()).isEqualTo(100.0);
  }

  @Test
  void shouldHandleEqualBalances() {
    double result = accuracyService.calculateErrorPercentage(new BigDecimal("12.34"), new BigDecimal("12.34"));

    assertThat(result).isEqualTo(0.0);
  }

  private Prediction createTestPrediction() {
    return Prediction.builder()
        .id(UUID.randomUUID())
        .accountId(testAccountId)
        .predictedFor(OffsetDateTime.now().plusDays(30))
        .predictedBalance(new BigDecimal("1000.00"))
        .predictedLow(new BigDecimal("900.00"))
        .predictedHigh(new BigDecimal("1100.00"))
        .confidenceScore(0.8)
        .predictionBasis("Test basis")
        .predictedAt(OffsetDateTime.now())
        .build();
  }

  private PredictionResponse createVerifiedPredictionResponse(double errorPercentage) {
    Prediction prediction = createTestPrediction();
    prediction.setActualBalance(new BigDecimal("950.00"));
    prediction.setErrorPercentage(errorPercentage);
    prediction.setVerifiedAt(OffsetDateTime.now());
    return mapper.toPredictionResponse(prediction);
  }
}