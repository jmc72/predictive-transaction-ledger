package com.jmc.prediction.config;

import com.jmc.rest.client.ledger.AccountsApi;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.ledger.TransactionsApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LedgerClientConfig {

  @Value("${services.ledger.url}")
  private String ledgerServiceUrl;

  @Bean
  public AccountsApi ledgerAccountsApi() {
    AccountsApi api = new AccountsApi();
    api.getApiClient().setBasePath(ledgerServiceUrl);
    return api;
  }

  @Bean
  public TransactionsApi ledgerTransactionsApi() {
    TransactionsApi api = new TransactionsApi();
    api.getApiClient().setBasePath(ledgerServiceUrl);
    return api;
  }

  @Bean
  public BalancesApi ledgerBalancesApi() {
    BalancesApi api = new BalancesApi();
    api.getApiClient().setBasePath(ledgerServiceUrl);
    return api;
  }
}