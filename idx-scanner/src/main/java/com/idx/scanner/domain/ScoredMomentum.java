package com.idx.scanner.domain;

import java.math.BigDecimal;

public record ScoredMomentum(
    int totalScore,
    int volumeScore,
    int priceScore,
    int foreignScore,
    int sectorScore,
    BigDecimal volumeRatio,
    BigDecimal priceChangePct,
    BigDecimal foreignNetBuy,
    BigDecimal sectorChangePct
) {}

