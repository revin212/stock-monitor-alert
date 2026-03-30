package com.idx.scanner.config;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "idx.scanner")
public class IdxScannerProperties {
  private Telegram telegram = new Telegram();
  private Ohlc ohlc = new Ohlc();
  private Sectors sectors = new Sectors();
  private Scan scan = new Scan();
  private Alert alert = new Alert();
  private Market market = new Market();

  @Data
  public static class Telegram {
    private String botToken;
    private String chatId;
  }

  @Data
  public static class Ohlc {
    private String apiKey;
  }

  @Data
  public static class Sectors {
    private String apiKey;
  }

  @Data
  public static class Scan {
    private int intervalMinutes = 5;
  }

  @Data
  public static class Alert {
    private int cooldownMinutes = 60;
    private int scoreThreshold = 70;
  }

  @Data
  public static class Market {
    /**
     * Optional list of IDX holidays (WIB) to skip scanning.
     * Keep it empty for v1 and fill later.
     */
    private List<LocalDate> holidays = new ArrayList<>();
  }
}

