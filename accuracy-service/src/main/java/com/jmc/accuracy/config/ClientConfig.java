package com.jmc.accuracy.config;

import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.prediction.PredictionsApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClientConfig {

  @Value("${services.ledger.url}")
  private String ledgerServiceUrl;

  @Value("${services.prediction.url}")
  private String predictionServiceUrl;

  @Bean
  public BalancesApi balancesApi() {
    BalancesApi api = new BalancesApi();
    api.getApiClient().setBasePath(ledgerServiceUrl);
    return api;
  }

  @Bean
  public PredictionsApi predictionsApi() {
    PredictionsApi api = new PredictionsApi();
    api.getApiClient().setBasePath(predictionServiceUrl);
    return api;
  }
}