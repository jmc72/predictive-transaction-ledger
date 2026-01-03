package com.jmc.ledger.repository;

import com.jmc.ledger.domain.Transaction;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

  List<Transaction> findByAccountIdOrderByTransactionTimestampAsc(UUID accountId);

  @Query("SELECT t FROM Transaction t WHERE t.account.id = :accountId " +
      "AND t.transactionTimestamp <= :asOf " +
      "ORDER BY t.transactionTimestamp ASC")
  List<Transaction> findByAccountIdUpToTimestamp(
      @Param("accountId") UUID accountId,
      @Param("asOf") Instant asOf
  );

  @Query("SELECT t FROM Transaction t WHERE t.account.id = :accountId " +
      "AND t.transactionTimestamp BETWEEN :start AND :end " +
      "ORDER BY t.transactionTimestamp ASC")
  List<Transaction> findByAccountIdBetween(
      @Param("accountId") UUID accountId,
      @Param("start") Instant start,
      @Param("end") Instant end
  );
}