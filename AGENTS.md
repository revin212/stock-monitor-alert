# Agent handoff (stock-monitor-alert)

## Current state (as of latest commit)
- Main app lives in `idx-scanner/` (Spring Boot + Postgres + Quartz).
- External APIs:
  - **OHLC.dev** for intraday + 5-day history (API key: `IDX_SCANNER_OHLC_API_KEY`).
  - **Sectors.app is optional** and will **not** be called unless `IDX_SCANNER_SECTORS_API_KEY` is set (paid plan). When unset, foreign/sector signals resolve to 0 without any HTTP calls.
- Caching tuned to reduce OHLC usage:
  - `intraday`: short TTL
  - `avgVol5d`: 24h TTL

## Local dev (DB in Docker, app on host)
- Start Postgres:
  - `cd idx-scanner`
  - `docker compose up -d` (maps to `localhost:5433`)
- Run app (host):
  - `mvn "-Dspring-boot.run.profiles=local" spring-boot:run`
- App uses Spring Security default login unless customized; check startup logs for “Using generated security password”.

## VPS hosting (Docker Compose: app + Postgres)
In `idx-scanner/`:
- `docker compose -f docker-compose.server.yml up -d --build`

Key env vars for hosted mode:
- `IDX_SCANNER_OHLC_API_KEY` (required for live OHLC calls)
- `IDX_SCANNER_SCAN_INTERVAL_MINUTES` (default in server compose is `60` to reduce API usage)
- Optional Telegram:
  - `IDX_SCANNER_TELEGRAM_BOT_TOKEN`
  - `IDX_SCANNER_TELEGRAM_CHAT_ID`

Notes:
- OHLC.dev free tier is **500 requests/month**, so “always-on” requires a high scan interval and/or a small ticker set.

