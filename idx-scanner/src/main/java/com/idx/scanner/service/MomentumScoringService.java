package com.idx.scanner.service;

import com.idx.scanner.domain.ScoredMomentum;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class MomentumScoringService {
  public ScoredMomentum score(
      BigDecimal volumeRatio,
      BigDecimal priceChangePct,
      BigDecimal foreignNetBuyIdr,
      BigDecimal sectorChangePct
  ) {
    int volumeScore = calcVolumeScore(volumeRatio);
    int priceScore = calcPriceScore(priceChangePct);
    int foreignScore = calcForeignScore(foreignNetBuyIdr);
    int sectorScore = calcSectorScore(sectorChangePct);
    int total = volumeScore + priceScore + foreignScore + sectorScore;

    return new ScoredMomentum(
        total,
        volumeScore,
        priceScore,
        foreignScore,
        sectorScore,
        nz(volumeRatio),
        nz(priceChangePct),
        nz(foreignNetBuyIdr),
        nz(sectorChangePct)
    );
  }

  // PRD cap: max 35
  private int calcVolumeScore(BigDecimal volumeRatio) {
    if (volumeRatio == null) return 0;
    if (volumeRatio.compareTo(BigDecimal.ZERO) <= 0) return 0;
    // PRD: min(rvol * 20, 35)
    BigDecimal points = volumeRatio.multiply(BigDecimal.valueOf(20));
    BigDecimal capped = points.min(BigDecimal.valueOf(35));
    return capped.setScale(0, RoundingMode.FLOOR).intValue();
  }

  // PRD cap: max 30
  private int calcPriceScore(BigDecimal priceChangePct) {
    if (priceChangePct == null) return 0;
    BigDecimal p = priceChangePct;
    if (between(p, bd("0.5"), bd("2.0"))) return 30;
    if (between(p, bd("0.3"), bd("0.5"))) return 15;
    if (between(p, bd("2.0"), bd("2.5"))) return 10;
    return 0;
  }

  // PRD cap: max 25
  private int calcForeignScore(BigDecimal foreignNetBuyIdr) {
    if (foreignNetBuyIdr == null) return 0;
    if (foreignNetBuyIdr.compareTo(BigDecimal.ZERO) <= 0) return 0;
    // PRD: min((foreignNetBuyIDR / 1_000_000_000) * 10, 25)
    BigDecimal billions = foreignNetBuyIdr.divide(BigDecimal.valueOf(1_000_000_000L), 8, RoundingMode.HALF_UP);
    BigDecimal points = billions.multiply(BigDecimal.valueOf(10));
    BigDecimal capped = points.min(BigDecimal.valueOf(25));
    return capped.setScale(0, RoundingMode.FLOOR).intValue();
  }

  private int calcSectorScore(BigDecimal sectorChangePct) {
    if (sectorChangePct == null) return 0;
    return sectorChangePct.compareTo(bd("0.5")) > 0 ? 10 : 0;
  }

  private static boolean between(BigDecimal v, BigDecimal lowInclusive, BigDecimal highExclusive) {
    return v.compareTo(lowInclusive) >= 0 && v.compareTo(highExclusive) < 0;
  }

  private static BigDecimal bd(String s) {
    return new BigDecimal(s);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}

