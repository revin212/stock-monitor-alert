INSERT INTO stocks (ticker, is_active)
VALUES
  ('ANTM', TRUE),
  ('ADRO', TRUE),
  ('FORE', TRUE),
  ('AADI', TRUE),
  ('BBRI', TRUE),
  ('BBCA', TRUE)
ON CONFLICT (ticker) DO NOTHING;

