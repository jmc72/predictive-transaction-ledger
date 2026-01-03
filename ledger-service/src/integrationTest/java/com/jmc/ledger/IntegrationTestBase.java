package com.jmc.ledger;

import com.jmc.rest.client.ledger.AccountsApi;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.ledger.TransactionsApi;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

  @LocalServerPort
  protected int port;

  protected AccountsApi accountsApi;
  protected TransactionsApi transactionsApi;
  protected BalancesApi balancesApi;

  @BeforeEach
  void setUpClients() {
    accountsApi = new AccountsApi();
    accountsApi.getApiClient().setBasePath("http://localhost:" + port);

    transactionsApi = new TransactionsApi();
    transactionsApi.getApiClient().setBasePath("http://localhost:" + port);

    balancesApi = new BalancesApi();
    balancesApi.getApiClient().setBasePath("http://localhost:" + port);
  }
}