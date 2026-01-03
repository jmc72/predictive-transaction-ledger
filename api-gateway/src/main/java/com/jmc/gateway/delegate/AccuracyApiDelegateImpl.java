package com.jmc.gateway.delegate;

import com.jmc.rest.client.accuracy.AccuracyApi;
import com.jmc.rest.model.AccuracyResponse;
import com.jmc.rest.model.PredictionResponse;
import com.jmc.rest.server.gateway.AccuracyApiDelegate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccuracyApiDelegateImpl implements AccuracyApiDelegate {

  private final AccuracyApi accuracyServiceApi;

  @Override
  public ResponseEntity<List<PredictionResponse>> verifyPredictions(UUID accountId, UUID predictionId) {

    log.info("Gateway: Verifying predictions for account {}", accountId);

    List<PredictionResponse> verified = accuracyServiceApi.verifyPredictions(
        accountId,
        predictionId
    );

    return ResponseEntity.ok(verified);
  }

  @Override
  public ResponseEntity<AccuracyResponse> getPredictionAccuracy(UUID accountId) {
    log.debug("Gateway: Getting accuracy for account {}", accountId);

    AccuracyResponse accuracy = accuracyServiceApi.getPredictionAccuracy(accountId);
    return ResponseEntity.ok(accuracy);
  }
}