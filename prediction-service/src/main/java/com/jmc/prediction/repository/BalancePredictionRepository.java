package com.jmc.prediction.repository;

import com.jmc.prediction.domain.BalancePrediction;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BalancePredictionRepository extends JpaRepository<BalancePrediction, UUID> {

  List<BalancePrediction> findByAccountIdOrderByPredictedForAsc(UUID accountId);

  Optional<BalancePrediction> findByIdAndAccountId(UUID id, UUID accountId);
}