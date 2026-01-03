package com.jmc.ledger.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jmc.common.exception.AccountNotFoundException;
import com.jmc.ledger.domain.Account;
import com.jmc.ledger.repository.AccountRepository;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class AccountServiceTest {

  private static final String TEST_ACCOUNT_NAME = "Test Account";

  @Mock
  private AccountRepository accountRepository;

  @InjectMocks
  private AccountService accountService;

  private Account testAccount;
  private UUID testAccountId;

  @BeforeEach
  void setUp() {
    testAccountId = UUID.randomUUID();

    testAccount = Account.builder()
        .id(testAccountId)
        .name(TEST_ACCOUNT_NAME)
        .createdAt(Instant.now())
        .build();
  }

  @Test
  void shouldCreateAccountSuccessfully() {
    when(accountRepository.save(any(Account.class))).thenReturn(testAccount);

    Account result = accountService.createAccount(TEST_ACCOUNT_NAME);

    assertThat(result.getId()).isEqualTo(testAccountId);
    assertThat(result.getName()).isEqualTo(TEST_ACCOUNT_NAME);
    assertThat(result.getCreatedAt()).isNotNull();

    verify(accountRepository, times(1)).save(argThat(account ->
        TEST_ACCOUNT_NAME.equals(account.getName())
    ));
  }

  @Test
  void shouldReturnAccountWhenExists() {
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.of(testAccount));

    Account result = accountService.getAccount(testAccountId);

    assertThat(result.getId()).isEqualTo(testAccountId);
    assertThat(result.getName()).isEqualTo(TEST_ACCOUNT_NAME);
    assertThat(result.getCreatedAt()).isNotNull();

    verify(accountRepository, times(1)).findById(testAccountId);
  }

  @Test
  void shouldThrowWhenNotFound() {
    when(accountRepository.findById(testAccountId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> accountService.getAccount(testAccountId))
        .isInstanceOf(AccountNotFoundException.class)
        .hasMessageContaining("Account not found: " + testAccountId);

    verify(accountRepository, times(1)).findById(testAccountId);
  }

  @Test
  void shouldReturnAllAccounts() {
    Account secondAccount = Account.builder()
        .id(UUID.randomUUID())
        .name("Second Account")
        .createdAt(Instant.now())
        .build();

    List<Account> accounts = Arrays.asList(testAccount, secondAccount);
    when(accountRepository.findAll()).thenReturn(accounts);

    List<Account> result = accountService.getAllAccounts();

    assertThat(result)
        .extracting(Account::getName)
        .containsExactlyInAnyOrder(TEST_ACCOUNT_NAME, "Second Account");

    verify(accountRepository, times(1)).findAll();
  }

  @Test
  void shouldReturnEmptyListWhenNoAccounts() {
    when(accountRepository.findAll()).thenReturn(Collections.emptyList());

    List<Account> result = accountService.getAllAccounts();

    assertThat(result).isEmpty();

    verify(accountRepository, times(1)).findAll();
  }
}