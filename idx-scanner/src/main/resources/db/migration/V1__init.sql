CREATE TABLE IF NOT EXISTS stocks (
  id BIGSERIAL PRIMARY KEY,
  ticker VARCHAR(10) NOT NULL UNIQUE,
  company_name VARCHAR(255),
  sector VARCHAR(100),
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS momentum_scores (
  id BIGSERIAL PRIMARY KEY,
  stock_id BIGINT NOT NULL REFERENCES stocks(id),
  score INTEGER NOT NULL,
  volume_score INTEGER,
  price_score INTEGER,
  foreign_score INTEGER,
  sector_score INTEGER,
  current_price NUMERIC(18, 2),
  volume_ratio NUMERIC(10, 4),
  price_change_pct NUMERIC(10, 4),
  foreign_net_buy NUMERIC(18, 2),
  scanned_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_momentum_scores_stock_scanned_at
  ON momentum_scores(stock_id, scanned_at DESC);

CREATE TABLE IF NOT EXISTS alert_logs (
  id BIGSERIAL PRIMARY KEY,
  stock_id BIGINT NOT NULL REFERENCES stocks(id),
  score INTEGER,
  entry_low NUMERIC(18, 2),
  entry_high NUMERIC(18, 2),
  tp_price NUMERIC(18, 2),
  sl_price NUMERIC(18, 2),
  alerted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  outcome VARCHAR(20),
  outcome_note TEXT
);

CREATE INDEX IF NOT EXISTS idx_alert_logs_stock_alerted_at
  ON alert_logs(stock_id, alerted_at DESC);

