package com.idx.scanner.service;

import com.idx.scanner.config.IdxScannerProperties;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MarketCalendarService {
  private static final ZoneId WIBM_ZONE = ZoneId.of("Asia/Jakarta");
  private static final LocalTime MARKET_OPEN = LocalTime.of(9, 0);
  private static final LocalTime MARKET_CLOSE = LocalTime.of(15, 15);
  private static final LocalTime PREMARKET_DIGEST_TIME = LocalTime.of(8, 30);

  private final IdxScannerProperties props;

  public ZoneId marketZone() {
    return WIBM_ZONE;
  }

  public boolean isTradingDay(ZonedDateTime nowWib) {
    LocalDate date = nowWib.toLocalDate();
    DayOfWeek dow = nowWib.getDayOfWeek();
    if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
      return false;
    }
    return !props.getMarket().getHolidays().contains(date);
  }

  public boolean isInTradingHours(ZonedDateTime nowWib) {
    if (!isTradingDay(nowWib)) {
      return false;
    }
    LocalTime t = nowWib.toLocalTime();
    return !t.isBefore(MARKET_OPEN) && !t.isAfter(MARKET_CLOSE);
  }

  public boolean isPremarketDigestMoment(ZonedDateTime nowWib) {
    if (!isTradingDay(nowWib)) {
      return false;
    }
    LocalTime t = nowWib.toLocalTime();
    return t.getHour() == PREMARKET_DIGEST_TIME.getHour() && t.getMinute() == PREMARKET_DIGEST_TIME.getMinute();
  }
}

