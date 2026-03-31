package com.idx.scanner.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.support.SimpleCacheManager;

@Configuration
public class CacheConfig {
  @Bean
  public CacheManager cacheManager() {
    // Separate TTLs to reduce external API calls, especially in hosted/free-tier mode.
    // - intraday: short TTL (fresh-ish quotes)
    // - avgVol5d: long TTL (daily volume baseline changes slowly)
    // - foreign/sector: medium TTL (and may be disabled if provider key is absent)
    var manager = new SimpleCacheManager();

    var intraday = new CaffeineCache(
        "intraday",
        Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(2))
            .maximumSize(10_000)
            .build()
    );

    var avgVol5d = new CaffeineCache(
        "avgVol5d",
        Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(24))
            .maximumSize(10_000)
            .build()
    );

    var foreignFlow = new CaffeineCache(
        "foreignFlow",
        Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(6))
            .maximumSize(10_000)
            .build()
    );

    var sectorPerf = new CaffeineCache(
        "sectorPerf",
        Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(6))
            .maximumSize(10_000)
            .build()
    );

    manager.setCaches(List.of(intraday, avgVol5d, foreignFlow, sectorPerf));
    return manager;
  }
}

