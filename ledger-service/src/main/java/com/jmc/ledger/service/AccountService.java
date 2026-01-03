package com.jmc.ledger.service;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.ledger.domain.Account;
import com.jmc.ledger.repository.AccountRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

  private final AccountRepository accountRepository;

  /**
   * Creates a new account with the specified name.
   *
   * @param name the name of the account to create
   * @return the created account with generated ID and timestamp
   */
  @Transactional
  public Account createAccount(String name) {
    log.info("Creating account: {}", name);

    Account account = Account.builder()
        .name(name)
        .build();

    return accountRepository.save(account);
  }

  /**
   * Retrieves an account by its unique identifier.
   *
   * @param id the unique identifier of the account
   * @return the account with the specified ID
   * @throws AccountNotFoundException if no account exists with the given ID
   */
  @Transactional(readOnly = true)
  public Account getAccount(UUID id) {
    log.debug("Fetching account: {}", id);

    return accountRepository.findById(id)
        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + id));
  }

  /**
   * Retrieves all accounts in the system.
   *
   * @return a list of all accounts, ordered by creation time
   */
  @Transactional(readOnly = true)
  public List<Account> getAllAccounts() {
    log.debug("Fetching all accounts");

    return accountRepository.findAll();
  }
}