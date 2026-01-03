package com.jmc.ledger.controller;

import com.jmc.ledger.domain.Account;
import com.jmc.ledger.mapper.AccountResponseMapper;
import com.jmc.ledger.service.AccountService;
import com.jmc.rest.model.AccountRequest;
import com.jmc.rest.model.AccountResponse;
import com.jmc.rest.server.ledger.AccountsApi;
import io.micrometer.core.annotation.Timed;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
@Timed
public class AccountsController implements AccountsApi {

  private final AccountService accountService;
  private final AccountResponseMapper mapper;

  @Override
  public ResponseEntity<AccountResponse> createAccount(AccountRequest accountRequest) {
    log.info("Creating account: {}", accountRequest.getName());
    Account createdAccount = accountService.createAccount(accountRequest.getName());
    return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(createdAccount));
  }

  @Override
  public ResponseEntity<AccountResponse> getAccount(UUID accountId) {
    log.debug("Getting account: {}", accountId);
    Account account = accountService.getAccount(accountId);
    return ResponseEntity.ok(mapper.toResponse(account));
  }

  @Override
  public ResponseEntity<List<AccountResponse>> listAccounts() {
    log.debug("Getting all accounts");
    List<Account> accounts = accountService.getAllAccounts();
    return ResponseEntity.ok(mapper.toResponseList(accounts));
  }
}