package com.jmc.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jmc.ledger.repository.AccountRepository;
import com.jmc.rest.model.AccountRequest;
import com.jmc.rest.model.AccountResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.HttpClientErrorException;

@DisplayName("Account API Integration Tests - Using Generated Clients")
class AccountIntegrationTest extends IntegrationTestBase {

  @Autowired
  private AccountRepository accountRepository;

  @AfterEach
  void cleanUp() {
    accountRepository.deleteAll();
  }

  @Test
  @DisplayName("Should create a new account")
  void testCreateAccount() {
    AccountRequest request = AccountRequest.builder()
        .name("Test Savings Account")
        .build();

    AccountResponse response = accountsApi.createAccount(request);

    assertThat(response.getName()).isEqualTo("Test Savings Account");
    assertThat(response.getCreatedAt()).isNotNull();
  }

  @Test
  @DisplayName("Should fail to create account with blank name")
  void testCreateAccountWithBlankName() {
    AccountRequest request = AccountRequest.builder()
        .name("")
        .build();

    assertThatThrownBy(() -> accountsApi.createAccount(request))
        .isInstanceOf(HttpClientErrorException.BadRequest.class);
  }

  @Test
  @DisplayName("Should list all accounts")
  void testListAccounts() {
    createAccount("Account 1");
    createAccount("Account 2");
    createAccount("Account 3");

    List<AccountResponse> accounts = accountsApi.listAccounts();

    assertThat(accounts)
        .extracting(AccountResponse::getName)
        .containsExactlyInAnyOrder("Account 1", "Account 2", "Account 3");
  }

  @Test
  @DisplayName("Should get account by ID")
  void testGetAccountById() {
    UUID accountId = createAccount("My Account");

    AccountResponse account = accountsApi.getAccount(accountId);

    assertThat(account.getId()).isEqualTo(accountId);
    assertThat(account.getName()).isEqualTo("My Account");
  }

  @Test
  @DisplayName("Should return 404 for non-existent account")
  void testGetNonExistentAccount() {
    assertThatThrownBy(() -> accountsApi.getAccount(UUID.randomUUID()))
        .isInstanceOf(HttpClientErrorException.NotFound.class);
  }

  @Test
  @DisplayName("Should handle null name validation")
  void testCreateAccountWithNullName() {
    AccountRequest request = AccountRequest.builder()
        .name(null)
        .build();

    assertThatThrownBy(() -> accountsApi.createAccount(request))
        .isInstanceOf(HttpClientErrorException.BadRequest.class);
  }

  private UUID createAccount(String name) {
    AccountRequest request = AccountRequest.builder()
        .name(name)
        .build();
    return accountsApi.createAccount(request).getId();
  }
}