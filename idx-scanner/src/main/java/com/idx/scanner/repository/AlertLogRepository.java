package com.idx.scanner.repository;

import com.idx.scanner.model.AlertLog;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlertLogRepository extends JpaRepository<AlertLog, Long> {
  @Query("""
      select count(al)
      from AlertLog al
      where al.stock.id = :stockId
        and al.alertedAt >= :since
      """)
  long countAlertsSince(@Param("stockId") long stockId, @Param("since") Instant since);
}

