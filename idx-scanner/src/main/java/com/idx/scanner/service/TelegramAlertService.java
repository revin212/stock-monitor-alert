package com.idx.scanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.idx.scanner.config.IdxScannerProperties;
import java.net.URI;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramAlertService {
  private final RestTemplate restTemplate = new RestTemplate();
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final IdxScannerProperties props;

  public boolean canSend() {
    return props.getTelegram().getBotToken() != null && !props.getTelegram().getBotToken().isBlank()
        && props.getTelegram().getChatId() != null && !props.getTelegram().getChatId().isBlank();
  }

  public boolean sendMessage(String text) {
    if (!canSend()) {
      log.warn("Telegram not configured; skipping send.");
      return false;
    }
    try {
      String token = props.getTelegram().getBotToken().trim();
      URI uri = URI.create("https://api.telegram.org/bot" + token + "/sendMessage");

      Map<String, Object> payload = Map.of(
          "chat_id", props.getTelegram().getChatId().trim(),
          "text", text,
          "parse_mode", "HTML",
          "disable_web_page_preview", true
      );

      String body = objectMapper.writeValueAsString(payload);
      RequestEntity<String> req = RequestEntity.post(uri)
          .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
          .body(body);

      ResponseEntity<String> res = restTemplate.exchange(req, String.class);
      if (!res.getStatusCode().is2xxSuccessful()) {
        log.warn("Telegram send failed: status={} body={}", res.getStatusCode(), res.getBody());
        return false;
      }
      return true;
    } catch (Exception e) {
      log.warn("Telegram send failed: {}", e.toString());
      return false;
    }
  }
}

