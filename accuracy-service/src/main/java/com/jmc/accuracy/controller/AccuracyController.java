package com.jmc.accuracy.controller;

import com.jmc.accuracy.domain.AccuracyMetrics;
import com.jmc.accuracy.domain.Prediction;
import com.jmc.accuracy.mapper.AccuracyMapper;
import com.jmc.accuracy.service.AccuracyService;
import com.jmc.rest.model.AccuracyResponse;
import com.jmc.rest.model.PredictionResponse;
import com.jmc.rest.server.accuracy.AccuracyApi;
import io.micrometer.core.annotation.Timed;
import java.util.Collections;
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
public class AccuracyController implements AccuracyApi {

  private final AccuracyService accuracyService;
  private final AccuracyMapper mapper;

  @Override
  public ResponseEntity<AccuracyResponse> getPredictionAccuracy(UUID accountId) {
    log.debug("Getting prediction accuracy for account: {}", accountId);
    AccuracyMetrics metrics = accuracyService.getAccuracyMetrics(accountId);
    return ResponseEntity.ok(mapper.toAccuracyResponse(metrics));
  }

  @Override
  public ResponseEntity<List<PredictionResponse>> verifyPredictions(UUID accountId,
                                                                    UUID predictionId) {
    log.info("Verifying predictions for account: {}", accountId);

    List<PredictionResponse> verified;

    if (predictionId != null) {
      Prediction prediction = accuracyService.verifyPredictionById(accountId, predictionId);
      verified = Collections.singletonList(mapper.toPredictionResponse(prediction));
    } else {
      List<Prediction> predictions = accuracyService.verifyDuePredictions(accountId);
      verified = predictions.stream().map(mapper::toPredictionResponse).collect(Collectors.toList());
    }

    return ResponseEntity.ok(verified);
  }
}