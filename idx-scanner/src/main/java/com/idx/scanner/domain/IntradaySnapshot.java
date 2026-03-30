package com.idx.scanner.domain;

import java.math.BigDecimal;

public record IntradaySnapshot(
    BigDecimal openPrice,
    BigDecimal currentPrice,
    BigDecimal volumeSoFar
) {}

