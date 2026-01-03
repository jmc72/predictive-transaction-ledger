package com.jmc.prediction.fixtures;

import static java.time.DayOfWeek.SATURDAY;

import com.jmc.prediction.domain.Transaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class TransactionFixtures {

  public static final UUID TEST_ACCOUNT_ID = UUID.randomUUID();

  private TransactionFixtures() {
  }

  public static List<Transaction> getTransactions() {
    return getTransactions(TEST_ACCOUNT_ID);
  }

  public static List<Transaction> getTransactions(UUID accountID) {
    OffsetDateTime sixMonthsAgo = OffsetDateTime.now().minusMonths(6);
    List<Transaction> transactions = getPayAndRent(accountID, sixMonthsAgo, 6);
    transactions.addAll(getWeeklyBigShop(accountID, sixMonthsAgo, 24));
    transactions.addAll(getRegularSmallShops(accountID, sixMonthsAgo, 24));
    transactions.addAll(getRandomExpenses(accountID, sixMonthsAgo, 6));
    return transactions;
  }

  public static List<Transaction> getWeeklyBigShop(UUID accountID, OffsetDateTime start, int weeks) {
    List<Transaction> transactions = new ArrayList<>();

    for (int i = 0; i < weeks; i++) {
      double amount = ((i % 4) * -10.00) - 400.00;
      transactions.add(Transaction.builder()
          .accountId(accountID)
          .transactionTimestamp(start.plusWeeks(i).with(SATURDAY).toInstant())
          .amount(BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP))
          .description(String.format("Sainsburys store #%d", i))
          .build());
    }

    return transactions;
  }

  public static List<Transaction> getPayAndRent(UUID accountID, OffsetDateTime start, int months) {
    List<Transaction> transactions = new ArrayList<>();

    for (int i = 0; i < months; i++) {
      transactions.add(Transaction.builder()
          .accountId(accountID)
          .transactionTimestamp(start.plusMonths(i).toInstant())
          .amount(new BigDecimal("3500.00"))
          .description(String.format("BIGCorp pay #%d", i))
          .build());
      transactions.add(Transaction.builder()
          .accountId(accountID)
          .transactionTimestamp(start.plusMonths(i).plusDays(5).toInstant())
          .amount(new BigDecimal("-1000.00"))
          .description(String.format("Landlord Co. #%d", i))
          .build());
    }

    return transactions;
  }

  public static List<Transaction> getRegularSmallShops(UUID accountID, OffsetDateTime start, int weeks) {
    List<Transaction> transactions = new ArrayList<>();

    for (int i = 0; i < weeks; i++) {
      for (int d = 1; d < 6; d++) {
        double amount = (((i % 3) + (d % 3)) * -5.00) - 30.00;
        transactions.add(Transaction.builder()
            .accountId(accountID)
            .transactionTimestamp(start.plusWeeks(i).with(DayOfWeek.of(d)).toInstant())
            .amount(BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP))
            .description(String.format("Co-Op Knockbreda #%d", i))
            .build());
      }
    }

    return transactions;
  }

  public static List<Transaction> getRandomExpenses(UUID accountID, OffsetDateTime start, int months) {
    List<Transaction> transactions = new ArrayList<>();

    List<String> randomExpenses = List.of("Plumber", "Boiler", "Service Car", "Fix Roof");
    for (int i = 0; i < months; i += 2) {
      transactions.add(Transaction.builder()
          .accountId(accountID)
          .transactionTimestamp(start.plusMonths(i).plusDays(14).toInstant())
          .amount(new BigDecimal("-500.00"))
          .description(randomExpenses.get(i % 4))
          .build());
    }

    return transactions;
  }
}
