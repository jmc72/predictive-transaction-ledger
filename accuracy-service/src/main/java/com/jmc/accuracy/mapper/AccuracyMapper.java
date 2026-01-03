package com.jmc.accuracy.mapper;

import com.jmc.accuracy.domain.AccuracyMetrics;
import com.jmc.accuracy.domain.Prediction;
import com.jmc.rest.model.AccuracyResponse;
import com.jmc.rest.model.PredictionRequest;
import com.jmc.rest.model.PredictionResponse;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class AccuracyMapper {

  public AccuracyResponse toAccuracyResponse(AccuracyMetrics metrics) {
    return AccuracyResponse.builder()
        .accountId(metrics.getAccountId())
        .totalPredictions(metrics.getTotalPredictions())
        .verifiedPredictions(metrics.getVerifiedPredictions())
        .averageErrorPercentage(metrics.getAverageErrorPercentage())
        .medianErrorPercentage(metrics.getMedianErrorPercentage())
        .predictions(metrics.getPredictions().stream().map(this::toPredictionResponse).collect(Collectors.toList()))
        .build();
  }

  public Prediction toPrediction(PredictionResponse response) {
    return Prediction.builder()
        .id(response.getId())
        .accountId(response.getAccountId())
        .predictedFor(response.getPredictedFor())
        .predictedFrom(response.getPredictedFrom())
        .predictedBalance(response.getPredictedBalance())
        .predictedLow(response.getPredictedLow())
        .predictedHigh(response.getPredictedHigh())
        .confidenceScore(response.getConfidenceScore())
        .predictionBasis(response.getPredictionBasis())
        .actualBalance(response.getActualBalance())
        .errorPercentage(response.getErrorPercentage())
        .predictedAt(response.getPredictedAt())
        .verifiedAt(response.getVerifiedAt())
        .build();
  }

  public PredictionResponse toPredictionResponse(Prediction prediction) {
    return PredictionResponse.builder()
        .id(prediction.getId())
        .accountId(prediction.getAccountId())
        .predictedFor(prediction.getPredictedFor())
        .predictedFrom(prediction.getPredictedFrom())
        .predictedBalance(prediction.getPredictedBalance())
        .predictedLow(prediction.getPredictedLow())
        .predictedHigh(prediction.getPredictedHigh())
        .confidenceScore(prediction.getConfidenceScore())
        .predictionBasis(prediction.getPredictionBasis())
        .actualBalance(prediction.getActualBalance())
        .errorPercentage(prediction.getErrorPercentage())
        .predictedAt(prediction.getPredictedAt())
        .verifiedAt(prediction.getVerifiedAt())
        .build();
  }

  public PredictionRequest toPredictionRequest(Prediction prediction) {
    return PredictionRequest.builder()
        .id(prediction.getId())
        .accountId(prediction.getAccountId())
        .actualBalance(prediction.getActualBalance())
        .errorPercentage(prediction.getErrorPercentage())
        .verifiedAt(prediction.getVerifiedAt())
        .build();
  }
}