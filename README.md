# stock-monitor-alert

IDX intraday momentum scanner that scores selected tickers every 5 minutes during market hours and sends Telegram buy alerts (TP +3% / SL -1%). Built with Spring Boot + Postgres + Quartz. Local dev uses Docker **only for Postgres**.

## Project layout
- `idx-scanner/`: Spring Boot app (main project)
- `IDX_Momentum_Scanner_PRD.md`: product requirements document (source spec)

## Prerequisites
- Java 21+
- Maven 3.9+
- Docker Desktop (for Postgres)

## Quick start (local, Option A)
1) Start Postgres (Docker)

```bash
cd idx-scanner
docker compose up -d
```

Note: this project maps Postgres to **localhost:5433** to avoid conflicts with other local Postgres containers.

2) Run the app (host)

```bash
cd idx-scanner
mvn spring-boot:run
```

3) Open the app
- `http://localhost:8080/`

## Configuration
All config is in `idx-scanner/src/main/resources/application.yml` and can be overridden with env vars.

Required for Telegram alerts:
- `IDX_SCANNER_TELEGRAM_BOT_TOKEN`
- `IDX_SCANNER_TELEGRAM_CHAT_ID`

Optional (data sources, when you’re ready to enable live API calls):
- `IDX_SCANNER_OHLC_API_KEY`
- `IDX_SCANNER_SECTORS_API_KEY`

Database (defaults already work with compose):
- `SPRING_DATASOURCE_URL` (default: `jdbc:postgresql://localhost:5433/idx_scanner`)
- `SPRING_DATASOURCE_USERNAME` (default: `idx`)
- `SPRING_DATASOURCE_PASSWORD` (default: `idx`)

## Database migrations (Flyway)
On startup the app applies migrations in:
- `idx-scanner/src/main/resources/db/migration/`

This includes:
- core tables (`stocks`, `momentum_scores`, `alert_logs`)
- Quartz tables for Postgres
- seed tickers: `ANTM, ADRO, FORE, AADI, BBRI, BBCA`

