package com.jmc.accuracy;

import com.jmc.rest.client.accuracy.AccuracyApi;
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

  @MockitoBean
  protected PredictionsApi predictionsApi;

  protected AccuracyApi accuracyApi;

  @BeforeEach
  void setUpClients() {
    accuracyApi = new AccuracyApi();
    accuracyApi.getApiClient().setBasePath("http://localhost:" + port);
  }
}