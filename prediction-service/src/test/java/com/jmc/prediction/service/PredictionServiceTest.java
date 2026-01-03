package com.jmc.prediction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.common.exception.PredictionNotFoundException;
import com.jmc.common.exception.ValidationException;
import com.jmc.prediction.algorithm.model.PredictionResult;
import com.jmc.prediction.algorithm.strategy.CombinedStrategy;
import com.jmc.prediction.domain.BalancePrediction;
import com.jmc.prediction.mapper.PredictionMapper;
import com.jmc.prediction.repository.BalancePredictionRepository;
import com.jmc.rest.client.ledger.AccountsApi;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.ledger.TransactionsApi;
import com.jmc.rest.model.AccountResponse;
import com.jmc.rest.model.BalanceResponse;
import com.jmc.rest.model.PredictionRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class PredictionServiceTest {

  @Mock
  private BalancesApi balancesApi;

  @Mock
  private TransactionsApi transactionsApi;

  @Mock
  private BalancePredictionRepository predictionRepository;

  @Mock
  private AccountsApi accountsApi;

  @Mock
  private CombinedStrategy combinedStrategy;

  @Spy
  private PredictionMapper predictionMapper;

  @InjectMocks
  private PredictionService predictionService;

  private UUID testAccountId;
  private BalanceResponse mockBalance;

  @BeforeEach
  void setUp() {
    testAccountId = UUID.randomUUID();

    mockBalance = BalanceResponse.builder()
        .accountId(testAccountId)
        .asOf(OffsetDateTime.now(ZoneOffset.UTC))
        .balance(new BigDecimal("1500.75"))
        .transactionCount(10)
        .build();
  }

  @Test
  void shouldPredictBalance() {
    final OffsetDateTime futureDate = OffsetDateTime.now(ZoneOffset.UTC).plusMonths(1);
    final OffsetDateTime pastDate = OffsetDateTime.now(ZoneOffset.UTC).minusMonths(6);
    when(balancesApi.getBalance(eq(testAccountId), isNull())).thenReturn(mockBalance);
    when(transactionsApi.getTransactions(eq(testAccountId), any(OffsetDateTime.class), any(OffsetDateTime.class)))
        .thenReturn(Collections.emptyList());

    PredictionResult mockResult = PredictionResult.builder()
        .expectedBalance(new BigDecimal("1600.00"))
        .lowBalance(new BigDecimal("1550.00"))
        .highBalance(new BigDecimal("1650.00"))
        .confidence(0.85)
        .basis("Trend analysis")
        .build();

    when(combinedStrategy.predict(anyList(), any(BigDecimal.class), any(Instant.class)))
        .thenReturn(mockResult);

    when(predictionRepository.save(any(BalancePrediction.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    BalancePrediction result = predictionService.predictBalance(testAccountId, futureDate, pastDate);

    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getPredictedFor()).isEqualTo(futureDate.toInstant());
    assertThat(result.getPredictedBalance()).isEqualTo(new BigDecimal("1600.00"));
    assertThat(result.getPredictedLow()).isEqualTo(new BigDecimal("1550.00"));
    assertThat(result.getPredictedHigh()).isEqualTo(new BigDecimal("1650.00"));
    assertThat(result.getConfidenceScore()).isEqualTo(0.85);
    assertThat(result.getPredictionBasis()).isEqualTo("Trend analysis");

    verify(balancesApi).getBalance(testAccountId, null);
    verify(transactionsApi).getTransactions(eq(testAccountId), any(OffsetDateTime.class), any(OffsetDateTime.class));
    verify(combinedStrategy).predict(anyList(), eq(mockBalance.getBalance()), eq(futureDate.toInstant()));
    verify(predictionRepository).save(any(BalancePrediction.class));
  }

  @Test
  void shouldThrowWhenAccountNotFound() {
    final OffsetDateTime futureDate = OffsetDateTime.now(ZoneOffset.UTC).plusMonths(1);
    final OffsetDateTime pastDate = OffsetDateTime.now(ZoneOffset.UTC).minusMonths(6);
    when(balancesApi.getBalance(eq(testAccountId), isNull()))
        .thenThrow(new AccountNotFoundException("Account not found test"));

    assertThatThrownBy(() -> predictionService.predictBalance(testAccountId, futureDate, pastDate))
        .isInstanceOf(AccountNotFoundException.class)
        .hasMessageContaining("Account not found");
  }

  @Test
  void shouldThrowWhenPredictingPastDate() {
    final OffsetDateTime pastDate = OffsetDateTime.now(ZoneOffset.UTC).minusMonths(6);

    assertThatThrownBy(() -> predictionService.predictBalance(testAccountId, pastDate, pastDate))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("Cannot predict past balances");
  }

  @Test
  void shouldHandleZeroCurrentBalance() {
    final OffsetDateTime futureDate = OffsetDateTime.now(ZoneOffset.UTC).plusMonths(1);
    final OffsetDateTime pastDate = OffsetDateTime.now(ZoneOffset.UTC).minusMonths(6);
    mockBalance.setBalance(BigDecimal.ZERO);

    when(balancesApi.getBalance(eq(testAccountId), isNull())).thenReturn(mockBalance);
    when(transactionsApi.getTransactions(eq(testAccountId), any(OffsetDateTime.class), any(OffsetDateTime.class)))
        .thenReturn(Collections.emptyList());

    PredictionResult mockResult = PredictionResult.builder()
        .expectedBalance(BigDecimal.ZERO)
        .lowBalance(new BigDecimal("-50.00"))
        .highBalance(new BigDecimal("50.00"))
        .confidence(0.5)
        .basis("Insufficient data")
        .build();

    when(combinedStrategy.predict(anyList(), any(BigDecimal.class), any(Instant.class)))
        .thenReturn(mockResult);

    when(predictionRepository.save(any(BalancePrediction.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    BalancePrediction result = predictionService.predictBalance(testAccountId, futureDate, pastDate);

    assertThat(result.getPredictedBalance()).isEqualTo(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY));
    verify(combinedStrategy).predict(anyList(), eq(BigDecimal.ZERO), any(Instant.class));
  }

  @Test
  void shouldHandleNegativeCurrentBalance() {
    final OffsetDateTime futureDate = OffsetDateTime.now(ZoneOffset.UTC).plusMonths(1);
    final OffsetDateTime pastDate = OffsetDateTime.now(ZoneOffset.UTC).minusMonths(6);
    BigDecimal negativeBalance = new BigDecimal("-200.00");
    mockBalance.setBalance(negativeBalance);

    when(balancesApi.getBalance(eq(testAccountId), isNull())).thenReturn(mockBalance);
    when(transactionsApi.getTransactions(eq(testAccountId), any(OffsetDateTime.class), any(OffsetDateTime.class)))
        .thenReturn(Collections.emptyList());

    PredictionResult mockResult = PredictionResult.builder()
        .expectedBalance(new BigDecimal("-150.00"))
        .lowBalance(new BigDecimal("-250.00"))
        .highBalance(new BigDecimal("-50.00"))
        .confidence(0.7)
        .basis("Recovery trend")
        .build();

    when(combinedStrategy.predict(anyList(), any(BigDecimal.class), any(Instant.class)))
        .thenReturn(mockResult);

    when(predictionRepository.save(any(BalancePrediction.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    BalancePrediction result = predictionService.predictBalance(testAccountId, futureDate, pastDate);

    assertThat(result.getPredictedBalance()).isEqualTo(new BigDecimal("-150.00"));
    verify(combinedStrategy).predict(anyList(), eq(negativeBalance), any(Instant.class));
  }

  @Test
  void shouldGetPrediction() {
    UUID predictionId = UUID.randomUUID();
    BalancePrediction mockPrediction = BalancePrediction.builder()
        .id(predictionId)
        .accountId(testAccountId)
        .predictedFor(OffsetDateTime.now().plusDays(30).toInstant())
        .predictedBalance(new BigDecimal("1500.00"))
        .confidenceScore(0.85)
        .build();

    when(predictionRepository.findByIdAndAccountId(predictionId, testAccountId))
        .thenReturn(Optional.of(mockPrediction));

    BalancePrediction result = predictionService.getPrediction(testAccountId, predictionId);

    assertThat(result.getId()).isEqualTo(predictionId);
    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getPredictedBalance()).isEqualTo(new BigDecimal("1500.00"));
    verify(predictionRepository).findByIdAndAccountId(predictionId, testAccountId);
  }

  @Test
  void shouldThrowWhenPredictionNotFound() {
    UUID predictionId = UUID.randomUUID();
    when(predictionRepository.findByIdAndAccountId(predictionId, testAccountId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> predictionService.getPrediction(testAccountId, predictionId))
        .isInstanceOf(PredictionNotFoundException.class)
        .hasMessageContaining("No prediction found");
  }

  @Test
  void shouldGetPredictions() {
    AccountResponse mockAccount = AccountResponse.builder()
        .id(testAccountId)
        .name("Test Account")
        .build();

    BalancePrediction prediction1 = BalancePrediction.builder()
        .id(UUID.randomUUID())
        .accountId(testAccountId)
        .predictedFor(OffsetDateTime.now().plusDays(15).toInstant())
        .predictedBalance(new BigDecimal("1400.00"))
        .build();

    BalancePrediction prediction2 = BalancePrediction.builder()
        .id(UUID.randomUUID())
        .accountId(testAccountId)
        .predictedFor(OffsetDateTime.now().plusDays(30).toInstant())
        .predictedBalance(new BigDecimal("1600.00"))
        .build();

    List<BalancePrediction> mockPredictions = Arrays.asList(prediction1, prediction2);

    when(accountsApi.getAccount(testAccountId)).thenReturn(mockAccount);
    when(predictionRepository.findByAccountIdOrderByPredictedForAsc(testAccountId))
        .thenReturn(mockPredictions);

    List<BalancePrediction> result = predictionService.getPredictions(testAccountId);

    assertThat(result).hasSize(2);
    assertThat(result)
        .extracting(BalancePrediction::getPredictedBalance)
        .containsExactly(new BigDecimal("1400.00"), new BigDecimal("1600.00"));
    verify(accountsApi).getAccount(testAccountId);
    verify(predictionRepository).findByAccountIdOrderByPredictedForAsc(testAccountId);
  }

  @Test
  void shouldGetEmptyPredictionsList() {
    AccountResponse mockAccount = AccountResponse.builder()
        .id(testAccountId)
        .name("Test Account")
        .build();

    when(accountsApi.getAccount(testAccountId)).thenReturn(mockAccount);
    when(predictionRepository.findByAccountIdOrderByPredictedForAsc(testAccountId))
        .thenReturn(Collections.emptyList());

    List<BalancePrediction> result = predictionService.getPredictions(testAccountId);

    assertThat(result).isEmpty();
    verify(accountsApi).getAccount(testAccountId);
    verify(predictionRepository).findByAccountIdOrderByPredictedForAsc(testAccountId);
  }

  @Test
  void shouldUpdateVerifiedPrediction() {
    UUID predictionId = UUID.randomUUID();
    OffsetDateTime verifiedAt = OffsetDateTime.now();

    BalancePrediction existingPrediction = BalancePrediction.builder()
        .id(predictionId)
        .accountId(testAccountId)
        .predictedFor(verifiedAt.minusDays(1).toInstant())
        .predictedBalance(new BigDecimal("1500.00"))
        .confidenceScore(0.85)
        .build();

    PredictionRequest request = PredictionRequest.builder()
        .id(predictionId)
        .accountId(testAccountId)
        .actualBalance(new BigDecimal("1450.00"))
        .errorPercentage(3.33)
        .verifiedAt(verifiedAt)
        .build();

    when(predictionRepository.findByIdAndAccountId(predictionId, testAccountId))
        .thenReturn(Optional.of(existingPrediction));
    when(predictionRepository.save(any(BalancePrediction.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    BalancePrediction result = predictionService.updateVerifiedPrediction(testAccountId, predictionId, request);

    assertThat(result.getId()).isEqualTo(predictionId);
    assertThat(result.getAccountId()).isEqualTo(testAccountId);
    assertThat(result.getPredictedFor()).isEqualTo(verifiedAt.minusDays(1).toInstant());
    assertThat(result.getPredictedBalance()).isEqualTo(new BigDecimal("1500.00"));
    assertThat(result.getConfidenceScore()).isEqualTo(0.85);
    assertThat(result.getActualBalance()).isEqualTo(new BigDecimal("1450.00"));
    assertThat(result.getErrorPercentage()).isEqualTo(3.33);
    assertThat(result.getVerifiedAt()).isEqualTo(verifiedAt.toInstant());
    verify(predictionRepository).findByIdAndAccountId(predictionId, testAccountId);
    verify(predictionRepository).save(any(BalancePrediction.class));
  }

  @Test
  void shouldThrowWhenUpdatingNonexistentPrediction() {
    UUID predictionId = UUID.randomUUID();
    PredictionRequest request = PredictionRequest.builder()
        .id(predictionId)
        .accountId(testAccountId)
        .actualBalance(new BigDecimal("1450.00"))
        .errorPercentage(3.33)
        .verifiedAt(OffsetDateTime.now())
        .build();

    when(predictionRepository.findByIdAndAccountId(predictionId, testAccountId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> predictionService.updateVerifiedPrediction(testAccountId, predictionId, request))
        .isInstanceOf(PredictionNotFoundException.class)
        .hasMessageContaining("No prediction found");
  }
}