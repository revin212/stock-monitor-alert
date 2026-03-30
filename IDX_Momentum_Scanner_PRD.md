IDX Intraday Momentum Scanner  |  PRD v1.0

**PRODUCT REQUIREMENTS DOCUMENT**

**IDX Intraday Momentum Scanner**

with Telegram Buy Signal Alerts

|**Version**|1\.0.0|
| -: | :- |
|**Status**|Ready for Development|
|**Stack**|Spring Boot 3.x + Java 21|
|**Market**|Indonesia Stock Exchange (IDX)|
|**Author**|Portfolio Project|


# **1. Project Overview**
## **1.1 Problem Statement**
Indonesian retail day traders using apps like Ajaib lack a tool that proactively identifies stocks with high intraday momentum potential before the move happens. Traders currently rely on manual chart scanning, which is slow, inconsistent, and causes missed entries.

|<p>**Core Pain Point**</p><p>I need to know WHICH stocks to watch and WHEN to enter — before the +3% move happens — so I can set my TP/SL on Ajaib and let it execute automatically.</p>|
| :- |

## **1.2 Solution**
A Spring Boot web application that continuously scans IDX-listed stocks during market hours, scores each stock against a multi-signal momentum algorithm, and fires a Telegram alert with a precise buy entry zone, TP price (+3%), and SL price (-1%) when a stock scores above the threshold.

## **1.3 Success Criteria**
- Alerts fire within 5 minutes of a qualifying signal forming
- Each alert includes: ticker, entry zone, exact TP price, exact SL price, and reason
- Zero alerts fire outside IDX market hours (09:00–15:15 WIB)
- Dashboard shows live momentum scores for all scanned stocks
- Alert history is persisted and reviewable
# **2. Scope & Constraints**
## **2.1 In Scope**
- IDX stock scanner using OHLC.dev and Sectors.app APIs
- Momentum scoring engine (volume, price, foreign flow, sector)
- Telegram Bot integration for push alerts
- Live dashboard (Thymeleaf + auto-refresh) showing scores
- Alert history log with outcome tracking
- Market hours awareness (IDX calendar + WIB timezone)
- Per-alert cooldown to prevent duplicate spam

## **2.2 Out of Scope**
- Automated trade execution — user enters trades manually on Ajaib
- Real-time bid/ask order book data
- Multi-user support — this is a personal tool
- Mobile app — Telegram handles mobile delivery
- Backtesting engine (potential future feature)

## **2.3 Market Constraints**

|**Constraint**|**Value**|**Impact**|
| :- | :- | :- |
|Trading Hours|09:00 – 15:15 WIB|Scanner active only in this window|
|Pre-session Scan|08:30 WIB daily|Morning watchlist digest via Telegram|
|Lot Size|Minimum 100 shares|All price calcs must respect IDX lot structure|
|Settlement|T+2|Noted in alert metadata|
|Holidays|IDX holiday calendar|No scanning on non-trading days|
# **3. Momentum Scoring Algorithm**
Each stock is scored 0–100 every 5 minutes during market hours. An alert fires when score ≥ 70. The score is a weighted sum of four signals:

## **3.1 Signal Breakdown**

|**Signal**|**Weight**|**Calculation Logic**|
| :- | :- | :- |
|Volume Spike|35%|Current volume vs 5-day average volume. Score = min((currentVol / avgVol) \* 20, 35)|
|Price Momentum|30%|% gain from open. Stocks up 0.5–2.0% score highest — early move, not exhausted|
|Foreign Net Buy|25%|Net foreign buy value today. Positive net buy = strong institutional signal on IDX|
|Sector Momentum|10%|If sector index is up >0.5% today, stocks in that sector get bonus points|

## **3.2 Alert Threshold Logic**

|<p>**Alert Fires When**</p><p>Score ≥ 70 AND stock has not been alerted in the last 60 minutes AND price move from open is between +0.3% and +2.5% (not already exhausted)</p>|
| :- |

## **3.3 Alert Message Format (Telegram)**
🚨 IDX SIGNAL — $BBRI

📈 Score      : 82/100

💰 Entry Zone : 4,780 – 4,820

✅ Take Profit : 4,950 (+3.0%)

🛑 Stop Loss  : 4,734 (-1.0%)

📊 Signals:

`  `• Volume  : 3.2x above 5d avg  (+28pts)

`  `• Price   : +0.8% from open    (+22pts)

`  `• Foreign : Net Buy +2.1B IDR  (+20pts)

`  `• Sector  : Banking +0.7%      (+12pts)

⏰ 10:34 WIB  |  Lot: 100 shares = 478,000 IDR
# **4. Technical Architecture**
## **4.1 Tech Stack**

|**Layer**|**Technology**|
| :- | :- |
|**Language**|Java 21 (LTS)|
|**Framework**|Spring Boot 3.x + Spring MVC|
|**ORM**|Spring Data JPA + Hibernate|
|**Database**|PostgreSQL 15|
|**Scheduler**|Quartz Scheduler|
|**Frontend**|Thymeleaf + Chart.js + HTMX (auto-refresh)|
|**Alerts**|Telegram Bot API (telegrambots library)|
|**Build Tool**|Maven|
|**Stock Data**|OHLC.dev API + Sectors.app API|
|**Auth**|Spring Security (basic, single user)|
|**Deployment**|Railway or Render (free tier)|

## **4.2 Project Structure**
src/main/java/com/idx/scanner/

`  `├── controller/

`  `│   ├── DashboardController.java

`  `│   └── AlertHistoryController.java

`  `├── service/

`  `│   ├── StockScannerService.java      ← main orchestrator

`  `│   ├── MomentumScoringService.java   ← algorithm

`  `│   ├── MarketDataService.java        ← API calls

`  `│   ├── TelegramAlertService.java     ← send alerts

`  `│   └── MarketCalendarService.java    ← IDX hours/holidays

`  `├── scheduler/

`  `│   ├── IntraDayScanner.java          ← every 5min, 09:00–15:15

`  `│   └── PreMarketScanner.java         ← 08:30 WIB daily

`  `├── model/

`  `│   ├── Stock.java

`  `│   ├── MomentumScore.java

`  `│   └── AlertLog.java

`  `└── repository/

`      `├── StockRepository.java

`      `└── AlertLogRepository.java

## **4.3 Data Flow**

|**Step**|**Action**|**Notes**|
| :- | :- | :- |
|Every 5 min|Quartz fires IntraDayScanner|Only between 09:00–15:15 WIB on trading days|
|Step 1|MarketDataService fetches OHLC + volume + foreign flow|Calls OHLC.dev and Sectors.app APIs|
|Step 2|MomentumScoringService scores each stock|Returns score 0–100 per ticker|
|Step 3|Score ≥ 70 and cooldown clear?|Check AlertLog table for last alert timestamp|
|Step 4|TelegramAlertService builds and sends message|Includes entry zone, TP, SL, lot cost|
|Step 5|AlertLog saved to PostgreSQL|Available in dashboard history view|
# **5. Database Schema**
## **5.1 Tables**
stocks

`  `id           BIGSERIAL PRIMARY KEY

`  `ticker       VARCHAR(10) NOT NULL UNIQUE

`  `company\_name VARCHAR(255)

`  `sector       VARCHAR(100)

`  `is\_active    BOOLEAN DEFAULT true

`  `created\_at   TIMESTAMP DEFAULT NOW()

momentum\_scores

`  `id              BIGSERIAL PRIMARY KEY

`  `stock\_id        BIGINT REFERENCES stocks(id)

`  `score           INTEGER NOT NULL

`  `volume\_score    INTEGER

`  `price\_score     INTEGER

`  `foreign\_score   INTEGER

`  `sector\_score    INTEGER

`  `current\_price   DECIMAL(12,2)

`  `volume\_ratio    DECIMAL(6,2)

`  `price\_change\_pct DECIMAL(6,2)

`  `foreign\_net\_buy DECIMAL(18,2)

`  `scanned\_at      TIMESTAMP DEFAULT NOW()

alert\_logs

`  `id           BIGSERIAL PRIMARY KEY

`  `stock\_id     BIGINT REFERENCES stocks(id)

`  `score        INTEGER

`  `entry\_low    DECIMAL(12,2)

`  `entry\_high   DECIMAL(12,2)

`  `tp\_price     DECIMAL(12,2)

`  `sl\_price     DECIMAL(12,2)

`  `alerted\_at   TIMESTAMP DEFAULT NOW()

`  `outcome      VARCHAR(20)    -- WIN | LOSS | MISSED | PENDING

`  `outcome\_note TEXT
# **6. API Integration**
## **6.1 OHLC.dev — Price & Volume Data**

|**Property**|**Detail**|
| :- | :- |
|**Endpoint**|GET /v1/stocks/{ticker}/intraday|
|**Data Retrieved**|Open, High, Low, Close, Volume per candle|
|**Usage**|Volume ratio calculation, price change from open|
|**Polling Frequency**|Every 5 minutes during market hours|
|**Rate Limit**|Cache responses — do not hammer the API per stock|

## **6.2 Sectors.app — Foreign Flow & Sector Data**

|**Property**|**Detail**|
| :- | :- |
|**Endpoint**|GET /api/v1/stocks/{ticker}/foreign-flow|
|**Data Retrieved**|Foreign net buy/sell value in IDR today|
|**Sector Index**|GET /api/v1/sectors/{sector}/performance|
|**Usage**|Foreign signal score + sector momentum bonus|

|<p>**Important**</p><p>Always implement a local in-memory cache (e.g. Caffeine Cache) with 4-minute TTL per ticker to avoid redundant API calls across the scan cycle. Log all API failures and skip scoring for that stock rather than crashing the scanner.</p>|
| :- |
# **7. Cursor Agent Prompting Guide**
Use these prompts sequentially in Cursor's Agent Mode. Each prompt is self-contained — include the relevant context from this PRD when pasting into Cursor.

## **Phase 1 — Project Bootstrap**

|<p>**Cursor Prompt 1**</p><p>Create a Spring Boot 3.x project with Java 21 using Maven. Include dependencies: Spring Web MVC, Spring Data JPA, PostgreSQL driver, Quartz Scheduler, Thymeleaf, Spring Security, Lombok, and telegrambots 6.x. Configure application.yml for PostgreSQL connection, Quartz in-database mode, and a custom property group "idx.scanner" with fields: telegram.bot-token, telegram.chat-id, ohlc.api-key, sectors.api-key, scan.interval-minutes=5, alert.cooldown-minutes=60, alert.score-threshold=70.</p>|
| :- |

|<p>**Cursor Prompt 2**</p><p>Create the full JPA entity model with these tables: stocks (id, ticker, company\_name, sector, is\_active, created\_at), momentum\_scores (id, stock\_id FK, score, volume\_score, price\_score, foreign\_score, sector\_score, current\_price, volume\_ratio, price\_change\_pct, foreign\_net\_buy, scanned\_at), alert\_logs (id, stock\_id FK, score, entry\_low, entry\_high, tp\_price, sl\_price, alerted\_at, outcome, outcome\_note). Create corresponding Spring Data JPA repositories for each entity.</p>|
| :- |

## **Phase 2 — Core Services**

|<p>**Cursor Prompt 3**</p><p>Create MarketCalendarService.java. It must: (1) determine if today is an IDX trading day by checking weekends and a hardcoded list of IDX holidays for the current year, (2) return true only if current time in Asia/Jakarta timezone is between 09:00 and 15:15, (3) return true for pre-market window between 08:15 and 08:45. All time comparisons must use ZonedDateTime with ZoneId.of("Asia/Jakarta").</p>|
| :- |

|<p>**Cursor Prompt 4**</p><p>Create MarketDataService.java that calls OHLC.dev and Sectors.app REST APIs using Spring's RestTemplate. Methods needed: (1) getIntradayData(String ticker) — returns current price, open price, and today's volume, (2) get5DayAvgVolume(String ticker) — returns average daily volume over last 5 trading days, (3) getForeignNetBuy(String ticker) — returns net foreign buy value in IDR today from Sectors.app, (4) getSectorPerformance(String sector) — returns sector index % change today. Implement Caffeine Cache with 4-minute TTL on all methods. Handle API errors gracefully by returning Optional.empty() — never throw exceptions.</p>|
| :- |

|<p>**Cursor Prompt 5**</p><p>Create MomentumScoringService.java implementing this exact algorithm: Score = volumeScore (max 35) + priceScore (max 30) + foreignScore (max 25) + sectorScore (max 10). volumeScore = min((currentVolume / avgVolume5d) \* 20, 35). priceScore: if priceChangePct between 0.5–2.0% = 30pts, between 0.3–0.5% = 15pts, between 2.0–2.5% = 10pts, else 0. foreignScore = min((foreignNetBuyIDR / 1\_000\_000\_000) \* 10, 25), 0 if negative. sectorScore = 10 if sectorChangePct > 0.5%, else 0. Return a MomentumScore object with all sub-scores populated.</p>|
| :- |

|<p>**Cursor Prompt 6**</p><p>Create TelegramAlertService.java using the telegrambots library. It must: (1) send a formatted message to the configured chat ID, (2) build the message using this exact format — include ticker, score, entry zone (currentPrice ±0.5%), TP price (currentPrice \* 1.03 rounded to nearest 10 IDR), SL price (currentPrice \* 0.99 rounded to nearest 10 IDR), all four signal scores with labels, timestamp in WIB, and lot cost (currentPrice \* 100 formatted as IDR). Include an AlertLogRepository save after every successful send.</p>|
| :- |

## **Phase 3 — Scheduler & Orchestration**

|<p>**Cursor Prompt 7**</p><p>Create IntraDayScanner.java using Quartz @DisallowConcurrentExecution. Schedule it every 5 minutes. It must: (1) check MarketCalendarService — if not in trading hours, do nothing and log skip reason, (2) fetch all active stocks from StockRepository, (3) for each stock call MarketDataService and MomentumScoringService, (4) persist the MomentumScore regardless of threshold, (5) if score ≥ 70, check AlertLogRepository for alerts in the last 60 minutes for this ticker — if none exist, call TelegramAlertService. Add structured logging at each step.</p>|
| :- |

|<p>**Cursor Prompt 8**</p><p>Create PreMarketScanner.java using Spring @Scheduled(cron = "0 30 8 \* \* MON-FRI", zone = "Asia/Jakarta"). It must check MarketCalendarService.isTradingDay() first, then query the last momentum\_scores from the previous day, sort by score descending, take top 10, and send a single Telegram message formatted as a morning watchlist digest with each ticker, its previous score, and the sector.</p>|
| :- |

## **Phase 4 — Dashboard & Frontend**

|<p>**Cursor Prompt 9**</p><p>Create DashboardController.java and a Thymeleaf template dashboard.html. The dashboard must show: (1) a live-updating table of all stocks with their latest momentum score, sub-scores, current price, and % change from open — sorted by score descending, (2) a status indicator showing if the scanner is currently active or in off-hours, (3) today's alert count. Use HTMX to auto-refresh the table every 30 seconds without full page reload. Style with minimal CSS — dark navy header, white table rows, green highlight for score ≥ 70.</p>|
| :- |

|<p>**Cursor Prompt 10**</p><p>Create AlertHistoryController.java and alert-history.html Thymeleaf template showing a paginated table of all past alerts from alert\_logs. Columns: date/time (WIB), ticker, score, entry zone, TP, SL, outcome (WIN/LOSS/MISSED/PENDING). Add a dropdown to manually update the outcome field of any alert — this is how I track which signals were profitable. Include a summary row at the top: total alerts, win rate %, average score of winners.</p>|
| :- |

## **Phase 5 — Polish & Deploy**

|<p>**Cursor Prompt 11**</p><p>Add the following production hardening: (1) Global exception handler using @ControllerAdvice that logs all unhandled exceptions with full stack trace but returns a clean error page, (2) API rate limit counter — log a warning if any external API is called more than 50 times per hour, (3) Health check endpoint at /actuator/health showing scanner status, last scan time, and total alerts today, (4) Add JUnit 5 + Mockito tests for MomentumScoringService covering all score boundary conditions.</p>|
| :- |

|<p>**Cursor Prompt 12**</p><p>Create a Railway deployment configuration. Generate: (1) Dockerfile using openjdk:21-slim as base, (2) railway.toml with build and start commands, (3) environment variable reference list for all sensitive values (API keys, Telegram token, DB URL), (4) a README.md with setup instructions including how to get OHLC.dev and Sectors.app API keys, how to create the Telegram bot using BotFather, and how to find your Telegram chat ID.</p>|
| :- |
# **8. Development Timeline**

|**Week**|**Focus**|**Cursor Prompts**|
| :- | :- | :- |
|Week 1|Project setup, entities, DB schema, API integration, scoring service|Prompts 1–5|
|Week 2|Telegram alerts, scheduler, market calendar, scanner orchestration|Prompts 6–8|
|Week 3|Dashboard, alert history, HTMX refresh, outcome tracking|Prompts 9–10|
|Week 4|Testing, hardening, Dockerfile, deploy to Railway, README|Prompts 11–12|

## **8.1 Cursor Workflow Tips**
- Start each session by opening the PRD in Cursor with @file PRD.md so the agent has full context
- Use Agent Mode for full feature implementation, Chat Mode for debugging specific errors
- After each prompt, test manually before moving to the next phase
- Commit to Git after each working phase — use Cursor's built-in Git panel
- If agent gets stuck, break the prompt into smaller pieces and use @codebase for context
# **9. .cursorrules File**
Create this file at the root of your project before starting. It guides every AI prompt in the codebase:

\# IDX Intraday Momentum Scanner — Cursor Rules

\## Project

Spring Boot 3.x + Java 21 + Maven + PostgreSQL + Thymeleaf + Telegram Bot

Personal day trading signal tool for Indonesia Stock Exchange (IDX)

\## Coding Standards

\- Use constructor injection, never @Autowired field injection

\- All services must be annotated with @Slf4j (Lombok) for logging

\- Use Optional<> for nullable returns from services

\- Never throw raw exceptions from services — log and return empty/default

\- All monetary values in IDR stored as DECIMAL(18,2)

\- All timestamps stored and compared in Asia/Jakarta timezone

\## IDX Domain Rules

\- Lot size = 100 shares minimum

\- Market hours: 09:00–15:15 WIB (Asia/Jakarta)

\- TP = entry \* 1.03, rounded to nearest 10 IDR

\- SL = entry \* 0.99, rounded to nearest 10 IDR

\- Alert score threshold = 70/100

\- Cooldown per ticker = 60 minutes

\## APIs

\- OHLC.dev: price and volume data

\- Sectors.app: foreign flow and sector performance

\- Always cache API responses with 4-minute TTL (Caffeine)

\- Never crash the scanner on API failure — skip and log
