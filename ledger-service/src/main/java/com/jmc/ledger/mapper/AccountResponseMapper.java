package com.jmc.ledger.mapper;

import static java.time.ZoneOffset.UTC;

import com.jmc.ledger.domain.Account;
import com.jmc.rest.model.AccountResponse;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class AccountResponseMapper {

  public AccountResponse toResponse(Account account) {
    return AccountResponse.builder()
        .id(account.getId())
        .name(account.getName())
        .createdAt(OffsetDateTime.ofInstant(account.getCreatedAt(), UTC))
        .build();
  }

  public List<AccountResponse> toResponseList(List<Account> accounts) {
    return accounts.stream()
        .map(this::toResponse)
        .collect(Collectors.toList());
  }
}
