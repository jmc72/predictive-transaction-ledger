package com.jmc.gateway.config;

import com.jmc.rest.client.accuracy.AccuracyApi;
import com.jmc.rest.client.ledger.AccountsApi;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.ledger.TransactionsApi;
import com.jmc.rest.client.prediction.PredictionsApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

  @Value("${services.ledger.url}")
  private String ledgerServiceUrl;

  @Value("${services.prediction.url}")
  private String predictionServiceUrl;

  @Value("${services.accuracy.url}")
  private String accuracyServiceUrl;

  @Bean
  public AccountsApi accountsApi() {
    AccountsApi api = new AccountsApi();
    api.getApiClient().setBasePath(ledgerServiceUrl);
    return api;
  }

  @Bean
  public TransactionsApi transactionsApi() {
    TransactionsApi api = new TransactionsApi();
    api.getApiClient().setBasePath(ledgerServiceUrl);
    return api;
  }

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

  @Bean
  public AccuracyApi accuracyApi() {
    AccuracyApi api = new AccuracyApi();
    api.getApiClient().setBasePath(accuracyServiceUrl);
    return api;
  }
}