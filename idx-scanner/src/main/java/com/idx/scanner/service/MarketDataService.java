package com.idx.scanner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.idx.scanner.config.IdxScannerProperties;
import com.idx.scanner.domain.IntradaySnapshot;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketDataService {
  private static final String CACHE_INTRADAY = "intraday";
  private static final String CACHE_AVG_VOL_5D = "avgVol5d";
  private static final String CACHE_FOREIGN = "foreignFlow";
  private static final String CACHE_SECTOR = "sectorPerf";

  // v1 defaults — can be moved to properties later
  private static final String OHLC_BASE_URL = "https://ohlc.dev";
  private static final String SECTORS_BASE_URL = "https://sectors.app";

  private final RestTemplate restTemplate = new RestTemplate();
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final IdxScannerProperties props;

  @Cacheable(cacheNames = CACHE_INTRADAY, key = "#ticker")
  public Optional<IntradaySnapshot> getIntradaySnapshot(String ticker) {
    try {
      // PRD: GET /v1/stocks/{ticker}/intraday
      URI uri = URI.create(OHLC_BASE_URL + "/v1/stocks/" + ticker + "/intraday");
      RequestEntity<Void> req = RequestEntity.get(uri)
          .header(HttpHeaders.ACCEPT, "application/json")
          .header("X-API-KEY", safe(props.getOhlc().getApiKey()))
          .build();

      ResponseEntity<String> res = restTemplate.exchange(req, String.class);
      if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
        return Optional.empty();
      }

      JsonNode root = objectMapper.readTree(res.getBody());

      // Flexible parsing: try common fields first; otherwise derive from last candle.
      BigDecimal open = decimalOrNull(root.at("/open"));
      BigDecimal current = decimalOrNull(root.at("/current"));
      BigDecimal volume = decimalOrNull(root.at("/volume"));

      if (open == null || current == null || volume == null) {
        // try candles array: [{open,close,volume}, ...]
        JsonNode candles = root.at("/candles");
        if (candles.isArray() && candles.size() > 0) {
          JsonNode first = candles.get(0);
          JsonNode last = candles.get(candles.size() - 1);
          if (open == null) open = decimalOrNull(first.get("open"));
          if (current == null) current = decimalOrNull(last.get("close"));
          if (volume == null) {
            BigDecimal sum = BigDecimal.ZERO;
            for (JsonNode c : candles) {
              BigDecimal v = decimalOrNull(c.get("volume"));
              if (v != null) sum = sum.add(v);
            }
            volume = sum;
          }
        }
      }

      if (open == null || current == null || volume == null) {
        return Optional.empty();
      }

      return Optional.of(new IntradaySnapshot(open, current, volume));
    } catch (Exception e) {
      log.warn("OHLC intraday fetch failed for {}: {}", ticker, e.toString());
      return Optional.empty();
    }
  }

  /**
   * v1 fallback: average DAILY volume across last 5 days.
   * Later we’ll upgrade to time-of-day RVOL using intraday history.
   */
  @Cacheable(cacheNames = CACHE_AVG_VOL_5D, key = "#ticker")
  public Optional<BigDecimal> get5DayAvgDailyVolume(String ticker) {
    try {
      // Not specified in PRD; placeholder endpoint shape.
      // If OHLC.dev has a different endpoint, we’ll adapt once we confirm the response.
      URI uri = URI.create(OHLC_BASE_URL + "/v1/stocks/" + ticker + "/history?days=5");
      RequestEntity<Void> req = RequestEntity.get(uri)
          .header(HttpHeaders.ACCEPT, "application/json")
          .header("X-API-KEY", safe(props.getOhlc().getApiKey()))
          .build();

      ResponseEntity<String> res = restTemplate.exchange(req, String.class);
      if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
        return Optional.empty();
      }
      JsonNode root = objectMapper.readTree(res.getBody());
      JsonNode days = root.at("/days");
      if (!days.isArray() || days.size() == 0) {
        return Optional.empty();
      }
      BigDecimal sum = BigDecimal.ZERO;
      int n = 0;
      for (JsonNode d : days) {
        BigDecimal v = decimalOrNull(d.get("volume"));
        if (v != null) {
          sum = sum.add(v);
          n++;
        }
      }
      if (n == 0) return Optional.empty();
      return Optional.of(sum.divide(BigDecimal.valueOf(n), 8, RoundingMode.HALF_UP));
    } catch (Exception e) {
      log.warn("OHLC 5d avg volume fetch failed for {}: {}", ticker, e.toString());
      return Optional.empty();
    }
  }

  @Cacheable(cacheNames = CACHE_FOREIGN, key = "#ticker")
  public Optional<BigDecimal> getForeignNetBuyIdr(String ticker) {
    try {
      // Sectors.app is optional (paid). If not configured, skip without calling the network.
      if (props.getSectors().getApiKey() == null || props.getSectors().getApiKey().isBlank()) {
        return Optional.empty();
      }
      URI uri = URI.create(SECTORS_BASE_URL + "/api/v1/stocks/" + ticker + "/foreign-flow");
      RequestEntity<Void> req = RequestEntity.get(uri)
          .header(HttpHeaders.ACCEPT, "application/json")
          .header("X-API-KEY", safe(props.getSectors().getApiKey()))
          .build();

      ResponseEntity<String> res = restTemplate.exchange(req, String.class);
      if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
        return Optional.empty();
      }
      JsonNode root = objectMapper.readTree(res.getBody());
      BigDecimal net = decimalOrNull(root.at("/net_buy"));
      if (net == null) net = decimalOrNull(root.at("/netBuy"));
      if (net == null) net = decimalOrNull(root.at("/net"));
      return Optional.ofNullable(net);
    } catch (Exception e) {
      log.warn("Sectors foreign flow fetch failed for {}: {}", ticker, e.toString());
      return Optional.empty();
    }
  }

  @Cacheable(cacheNames = CACHE_SECTOR, key = "#sector")
  public Optional<BigDecimal> getSectorChangePct(String sector) {
    try {
      if (sector == null || sector.isBlank()) return Optional.empty();
      // Sectors.app is optional (paid). If not configured, skip without calling the network.
      if (props.getSectors().getApiKey() == null || props.getSectors().getApiKey().isBlank()) {
        return Optional.empty();
      }
      URI uri = URI.create(SECTORS_BASE_URL + "/api/v1/sectors/" + sector + "/performance");
      RequestEntity<Void> req = RequestEntity.get(uri)
          .header(HttpHeaders.ACCEPT, "application/json")
          .header("X-API-KEY", safe(props.getSectors().getApiKey()))
          .build();

      ResponseEntity<String> res = restTemplate.exchange(req, String.class);
      if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
        return Optional.empty();
      }
      JsonNode root = objectMapper.readTree(res.getBody());
      BigDecimal pct = decimalOrNull(root.at("/change_pct"));
      if (pct == null) pct = decimalOrNull(root.at("/changePct"));
      if (pct == null) pct = decimalOrNull(root.at("/pct"));
      return Optional.ofNullable(pct);
    } catch (Exception e) {
      log.warn("Sectors sector performance fetch failed for {}: {}", sector, e.toString());
      return Optional.empty();
    }
  }

  private static String safe(String v) {
    return v == null ? "" : v;
  }

  private static BigDecimal decimalOrNull(JsonNode node) {
    if (node == null || node.isMissingNode() || node.isNull()) return null;
    if (node.isNumber()) return node.decimalValue();
    if (node.isTextual()) {
      String s = node.asText().trim();
      if (s.isEmpty()) return null;
      try {
        return new BigDecimal(s);
      } catch (NumberFormatException ignored) {
        return null;
      }
    }
    return null;
  }
}

