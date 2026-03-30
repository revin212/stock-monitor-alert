package com.idx.scanner.repository;

import com.idx.scanner.model.MomentumScore;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MomentumScoreRepository extends JpaRepository<MomentumScore, Long> {
  @Query("""
      select ms
      from MomentumScore ms
      where ms.stock.id = :stockId
      order by ms.scannedAt desc
      """)
  Optional<MomentumScore> findLatestByStockId(@Param("stockId") long stockId);
}

