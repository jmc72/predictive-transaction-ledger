package com.jmc.gateway.delegate;

import com.jmc.rest.client.prediction.PredictionsApi;
import com.jmc.rest.model.PredictionResponse;
import com.jmc.rest.server.gateway.PredictionsApiDelegate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PredictionsApiDelegateImpl implements PredictionsApiDelegate {

  private final PredictionsApi predictionServiceApi;

  @Override
  public ResponseEntity<PredictionResponse> predictBalance(
      UUID accountId,
      OffsetDateTime predictFor,
      OffsetDateTime predictFrom) {

    log.info("Gateway: Predicting balance for account {} at {}", accountId, predictFor);

    PredictionResponse prediction = predictionServiceApi.predictBalance(
        accountId,
        predictFor,
        predictFrom
    );

    return ResponseEntity.ok(prediction);
  }

  @Override
  public ResponseEntity<List<PredictionResponse>> getPredictions(UUID accountId) {
    log.debug("Gateway: Getting predictions for account {}", accountId);

    List<PredictionResponse> predictions = predictionServiceApi.getPredictions(accountId);
    return ResponseEntity.ok(predictions);
  }
}