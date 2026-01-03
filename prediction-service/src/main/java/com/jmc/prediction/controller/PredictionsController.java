package com.jmc.prediction.controller;

import com.jmc.prediction.domain.BalancePrediction;
import com.jmc.prediction.mapper.PredictionMapper;
import com.jmc.prediction.service.PredictionService;
import com.jmc.rest.model.PredictionRequest;
import com.jmc.rest.model.PredictionResponse;
import com.jmc.rest.server.prediction.PredictionsApi;
import io.micrometer.core.annotation.Timed;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
@Timed
public class PredictionsController implements PredictionsApi {

  private final PredictionService predictionService;
  private final PredictionMapper mapper;

  @Override
  public ResponseEntity<PredictionResponse> getPrediction(UUID accountId, UUID predictionId) {
    log.debug("Getting prediction for account: {} and id: {}", accountId, predictionId);
    BalancePrediction prediction = predictionService.getPrediction(accountId, predictionId);
    return ResponseEntity.ok(mapper.toResponse(prediction));
  }

  @Override
  public ResponseEntity<List<PredictionResponse>> getPredictions(UUID accountId) {
    log.debug("Getting predictions for account: {}", accountId);
    List<BalancePrediction> predictions = predictionService.getPredictions(accountId);
    return ResponseEntity.ok(predictions.stream().map(mapper::toResponse).collect(Collectors.toList()));
  }

  @Override
  public ResponseEntity<PredictionResponse> predictBalance(UUID accountId,
                                                           OffsetDateTime predictFor,
                                                           OffsetDateTime predictFromParam) {
    OffsetDateTime predictFrom = predictFromParam == null
        ? OffsetDateTime.now().minusMonths(6)
        : predictFromParam;
    log.info("Predicting balance for account {} at {}, from {}", accountId, predictFor, predictFrom);
    BalancePrediction prediction = predictionService.predictBalance(accountId, predictFor, predictFrom);
    return ResponseEntity.ok(mapper.toResponse(prediction));
  }

  @Override
  public ResponseEntity<PredictionResponse> updatePrediction(UUID accountId,
                                                             UUID predictionId,
                                                             PredictionRequest request) {
    BalancePrediction updatedPrediction = predictionService.updateVerifiedPrediction(accountId, predictionId, request);
    return ResponseEntity.ok(mapper.toResponse(updatedPrediction));
  }
}