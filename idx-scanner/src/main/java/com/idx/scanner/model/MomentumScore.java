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
@Table(name = "momentum_scores")
public class MomentumScore {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "stock_id", nullable = false)
  private Stock stock;

  @Column(nullable = false)
  private int score;

  @Column(name = "volume_score")
  private Integer volumeScore;

  @Column(name = "price_score")
  private Integer priceScore;

  @Column(name = "foreign_score")
  private Integer foreignScore;

  @Column(name = "sector_score")
  private Integer sectorScore;

  @Column(name = "current_price", precision = 18, scale = 2)
  private BigDecimal currentPrice;

  @Column(name = "volume_ratio", precision = 10, scale = 4)
  private BigDecimal volumeRatio;

  @Column(name = "price_change_pct", precision = 10, scale = 4)
  private BigDecimal priceChangePct;

  @Column(name = "foreign_net_buy", precision = 18, scale = 2)
  private BigDecimal foreignNetBuy;

  @Column(name = "scanned_at", nullable = false)
  private Instant scannedAt;

  @PrePersist
  void prePersist() {
    if (scannedAt == null) {
      scannedAt = Instant.now();
    }
  }
}

