package com.jmc.prediction;

import com.jmc.rest.client.ledger.AccountsApi;
import com.jmc.rest.client.ledger.BalancesApi;
import com.jmc.rest.client.ledger.TransactionsApi;
import com.jmc.rest.client.prediction.PredictionsApi;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

  @LocalServerPort
  protected int port;

  @MockitoBean
  protected BalancesApi balancesApi;

  @MockitoBean
  protected TransactionsApi transactionsApi;

  @MockitoBean
  protected AccountsApi accountsApi;

  protected PredictionsApi predictionsApi;

  @BeforeEach
  void setUpClients() {
    predictionsApi = new PredictionsApi();
    predictionsApi.getApiClient().setBasePath("http://localhost:" + port);
  }
}