package com.idx.scanner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "alert_logs")
public class AlertLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "stock_id", nullable = false)
  private Stock stock;

  private Integer score;

  @Column(name = "entry_low", precision = 18, scale = 2)
  private BigDecimal entryLow;

  @Column(name = "entry_high", precision = 18, scale = 2)
  private BigDecimal entryHigh;

  @Column(name = "tp_price", precision = 18, scale = 2)
  private BigDecimal tpPrice;

  @Column(name = "sl_price", precision = 18, scale = 2)
  private BigDecimal slPrice;

  @Column(name = "alerted_at", nullable = false)
  private Instant alertedAt;

  @Column(length = 20)
  private String outcome;

  @Column(name = "outcome_note")
  private String outcomeNote;

  @PrePersist
  void prePersist() {
    if (alertedAt == null) {
      alertedAt = Instant.now();
    }
  }
}

