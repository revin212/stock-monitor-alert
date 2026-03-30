package com.idx.scanner.service;

import com.idx.scanner.config.IdxScannerProperties;
import com.idx.scanner.domain.IdxPriceUtils;
import com.idx.scanner.domain.IdxPriceUtils.Rounding;
import com.idx.scanner.domain.IntradaySnapshot;
import com.idx.scanner.domain.ScoredMomentum;
import com.idx.scanner.model.AlertLog;
import com.idx.scanner.model.MomentumScore;
import com.idx.scanner.model.Stock;
import com.idx.scanner.repository.AlertLogRepository;
import com.idx.scanner.repository.MomentumScoreRepository;
import com.idx.scanner.repository.StockRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockScannerService {
  private static final BigDecimal ENTRY_BAND_PCT = new BigDecimal("0.005"); // ±0.5%

  private final IdxScannerProperties props;
  private final StockRepository stockRepository;
  private final MomentumScoreRepository momentumScoreRepository;
  private final AlertLogRepository alertLogRepository;

  private final MarketCalendarService marketCalendarService;
  private final MarketDataService marketDataService;
  private final MomentumScoringService scoringService;
  private final TelegramAlertService telegramAlertService;

  @Transactional
  public void scanOnce() {
    ZonedDateTime nowWib = ZonedDateTime.now(marketCalendarService.marketZone());
    if (!marketCalendarService.isInTradingHours(nowWib)) {
      log.info("Scan skipped (off-hours): {}", nowWib);
      return;
    }

    List<Stock> stocks = stockRepository.findAllByActiveTrueOrderByTickerAsc();
    log.info("Scanning {} active stocks...", stocks.size());

    for (Stock stock : stocks) {
      try {
        scanOne(stock, nowWib);
      } catch (Exception e) {
        log.warn("Scan failed for {}: {}", stock.getTicker(), e.toString());
      }
    }
  }

  private void scanOne(Stock stock, ZonedDateTime nowWib) {
    String ticker = stock.getTicker();

    Optional<IntradaySnapshot> snapOpt = marketDataService.getIntradaySnapshot(ticker);
    Optional<BigDecimal> avgVolOpt = marketDataService.get5DayAvgDailyVolume(ticker);
    Optional<BigDecimal> foreignOpt = marketDataService.getForeignNetBuyIdr(ticker);
    Optional<BigDecimal> sectorPctOpt = marketDataService.getSectorChangePct(stock.getSector());

    if (snapOpt.isEmpty() || avgVolOpt.isEmpty()) {
      log.info("Skipping {}: missing intraday or avg volume data", ticker);
      return;
    }

    IntradaySnapshot snap = snapOpt.get();
    BigDecimal open = snap.openPrice();
    BigDecimal current = snap.currentPrice();
    BigDecimal vol = snap.volumeSoFar();
    BigDecimal avgVol = avgVolOpt.get();

    if (open.compareTo(BigDecimal.ZERO) <= 0 || avgVol.compareTo(BigDecimal.ZERO) <= 0) {
      log.info("Skipping {}: invalid open/avgVol", ticker);
      return;
    }

    BigDecimal priceChangePct = current
        .subtract(open)
        .divide(open, 8, RoundingMode.HALF_UP)
        .multiply(BigDecimal.valueOf(100));

    // v1 fallback volume ratio (not time-normalized yet)
    BigDecimal volumeRatio = vol.divide(avgVol, 8, RoundingMode.HALF_UP);

    BigDecimal foreignNet = foreignOpt.orElse(BigDecimal.ZERO);
    BigDecimal sectorPct = sectorPctOpt.orElse(BigDecimal.ZERO);

    ScoredMomentum scored = scoringService.score(volumeRatio, priceChangePct, foreignNet, sectorPct);

    MomentumScore ms = new MomentumScore();
    ms.setStock(stock);
    ms.setScore(scored.totalScore());
    ms.setVolumeScore(scored.volumeScore());
    ms.setPriceScore(scored.priceScore());
    ms.setForeignScore(scored.foreignScore());
    ms.setSectorScore(scored.sectorScore());
    ms.setCurrentPrice(current);
    ms.setVolumeRatio(volumeRatio);
    ms.setPriceChangePct(priceChangePct);
    ms.setForeignNetBuy(foreignNet);
    ms.setScannedAt(Instant.now());
    momentumScoreRepository.save(ms);

    maybeAlert(stock, snap, scored, nowWib);
  }

  private void maybeAlert(Stock stock, IntradaySnapshot snap, ScoredMomentum scored, ZonedDateTime nowWib) {
    int threshold = props.getAlert().getScoreThreshold();
    if (scored.totalScore() < threshold) return;

    // Guardrail: only early move (0.3% to 2.5%) so it’s not already exhausted
    BigDecimal p = scored.priceChangePct();
    if (p.compareTo(new BigDecimal("0.3")) < 0 || p.compareTo(new BigDecimal("2.5")) >= 0) return;

    Instant since = Instant.now().minusSeconds((long) props.getAlert().getCooldownMinutes() * 60L);
    long recentAlerts = alertLogRepository.countAlertsSince(stock.getId(), since);
    if (recentAlerts > 0) return;

    BigDecimal current = snap.currentPrice();
    BigDecimal entryLow = IdxPriceUtils.roundToTick(current.multiply(BigDecimal.ONE.subtract(ENTRY_BAND_PCT)), Rounding.NEAREST);
    BigDecimal entryHigh = IdxPriceUtils.roundToTick(current.multiply(BigDecimal.ONE.add(ENTRY_BAND_PCT)), Rounding.NEAREST);
    BigDecimal tp = IdxPriceUtils.roundToTick(current.multiply(new BigDecimal("1.03")), Rounding.DOWN);
    BigDecimal sl = IdxPriceUtils.roundToTick(current.multiply(new BigDecimal("0.99")), Rounding.UP);

    String msg = formatTelegramMessage(stock.getTicker(), scored, entryLow, entryHigh, tp, sl, current, nowWib);
    boolean sent = telegramAlertService.sendMessage(msg);
    if (!sent) return;

    AlertLog al = new AlertLog();
    al.setStock(stock);
    al.setScore(scored.totalScore());
    al.setEntryLow(entryLow);
    al.setEntryHigh(entryHigh);
    al.setTpPrice(tp);
    al.setSlPrice(sl);
    al.setAlertedAt(Instant.now());
    al.setOutcome("PENDING");
    alertLogRepository.save(al);
  }

  private static String formatTelegramMessage(
      String ticker,
      ScoredMomentum scored,
      BigDecimal entryLow,
      BigDecimal entryHigh,
      BigDecimal tp,
      BigDecimal sl,
      BigDecimal current,
      ZonedDateTime nowWib
  ) {
    NumberFormat idr = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
    idr.setMaximumFractionDigits(0);
    idr.setRoundingMode(RoundingMode.HALF_UP);

    BigDecimal lotCost = current.multiply(BigDecimal.valueOf(100));

    return """
        <b>🚨 IDX SIGNAL — %s</b>

        <b>📈 Score</b>: %d/100

        <b>💰 Entry Zone</b>: %s – %s
        <b>✅ Take Profit</b>: %s (+3.0%%)
        <b>🛑 Stop Loss</b>: %s (-1.0%%)

        <b>📊 Signals</b>:
        • Volume : %sx (+%dpts)
        • Price  : %+s%% from open (+%dpts)
        • Foreign: Net %s (+%dpts)
        • Sector : %+s%% (+%dpts)

        <b>⏰</b> %s WIB | <b>Lot</b>: %s
        """.formatted(
        ticker,
        scored.totalScore(),
        entryLow.toPlainString(),
        entryHigh.toPlainString(),
        tp.toPlainString(),
        sl.toPlainString(),
        scored.volumeRatio().setScale(2, RoundingMode.HALF_UP).toPlainString(),
        scored.volumeScore(),
        scored.priceChangePct().setScale(2, RoundingMode.HALF_UP).toPlainString(),
        scored.priceScore(),
        idr.format(scored.foreignNetBuy()),
        scored.foreignScore(),
        scored.sectorChangePct().setScale(2, RoundingMode.HALF_UP).toPlainString(),
        scored.sectorScore(),
        nowWib.toLocalTime().withSecond(0).withNano(0),
        idr.format(lotCost)
    );
  }
}

