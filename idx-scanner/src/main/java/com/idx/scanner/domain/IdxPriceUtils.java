package com.idx.scanner.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class IdxPriceUtils {
  private IdxPriceUtils() {}

  public enum Rounding {
    UP,
    DOWN,
    NEAREST
  }

  /**
   * IDX tick-size (fraksi harga) v1 approximation (commonly used bands):
   * < 200 => 1
   * 200-<500 => 2
   * 500-<2000 => 5
   * 2000-<5000 => 10
   * >= 5000 => 25
   */
  public static BigDecimal tickSizeFor(BigDecimal price) {
    if (price == null) {
      return BigDecimal.ONE;
    }
    BigDecimal p = price.max(BigDecimal.ZERO);
    if (p.compareTo(BigDecimal.valueOf(200)) < 0) return BigDecimal.valueOf(1);
    if (p.compareTo(BigDecimal.valueOf(500)) < 0) return BigDecimal.valueOf(2);
    if (p.compareTo(BigDecimal.valueOf(2000)) < 0) return BigDecimal.valueOf(5);
    if (p.compareTo(BigDecimal.valueOf(5000)) < 0) return BigDecimal.valueOf(10);
    return BigDecimal.valueOf(25);
  }

  public static BigDecimal roundToTick(BigDecimal price, Rounding rounding) {
    if (price == null) return null;
    BigDecimal tick = tickSizeFor(price);
    if (tick.signum() <= 0) return price;

    BigDecimal steps = price.divide(tick, 0,
        rounding == Rounding.UP ? RoundingMode.CEILING :
            rounding == Rounding.DOWN ? RoundingMode.FLOOR :
                RoundingMode.HALF_UP);
    return steps.multiply(tick);
  }

  public static BigDecimal pct(BigDecimal base, BigDecimal pct) {
    if (base == null || pct == null) return null;
    return base.multiply(BigDecimal.ONE.add(pct));
  }
}

