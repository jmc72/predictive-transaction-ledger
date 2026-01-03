package com.jmc.prediction.meters;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Meters {

  @Autowired
  private final MeterRegistry meterRegistry;

  public Timer predictionTimer(String predictionStrategyName) {
    return meterRegistry.timer("prediction.processing", Tags.of("predictionStrategy", predictionStrategyName));
  }
}
