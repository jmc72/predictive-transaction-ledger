package com.jmc.gateway.delegate;

import com.jmc.rest.client.ledger.AccountsApi;
import com.jmc.rest.model.AccountRequest;
import com.jmc.rest.model.AccountResponse;
import com.jmc.rest.server.gateway.AccountsApiDelegate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccountsApiDelegateImpl implements AccountsApiDelegate {

  private final AccountsApi ledgerAccountsApi;

  @Override
  public ResponseEntity<AccountResponse> createAccount(AccountRequest accountRequest) {
    log.info("Gateway: Creating account: {}", accountRequest.getName());

    AccountResponse response = ledgerAccountsApi.createAccount(accountRequest);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @Override
  public ResponseEntity<List<AccountResponse>> listAccounts() {
    log.debug("Gateway: Listing all accounts");

    List<AccountResponse> accounts = ledgerAccountsApi.listAccounts();
    return ResponseEntity.ok(accounts);
  }

  @Override
  public ResponseEntity<AccountResponse> getAccount(UUID accountId) {
    log.debug("Gateway: Getting account: {}", accountId);

    AccountResponse account = ledgerAccountsApi.getAccount(accountId);
    return ResponseEntity.ok(account);
  }
}