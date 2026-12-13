CREATE TABLE IF NOT EXISTS trips (
  digest TEXT PRIMARY KEY,
  snapshot TEXT NOT NULL,
  revision INTEGER NOT NULL DEFAULT 1,
  expires INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS expire_trips ON trips(expires);

-- Reservations outlive a failed request so it cannot refund the daily quota.
-- No session, account, address, raw place name or prompt is recorded.
CREATE TABLE IF NOT EXISTS destination_art_slots (
  place_hash BLOB NOT NULL,
  started INTEGER NOT NULL,
  PRIMARY KEY (place_hash, started)
);
CREATE INDEX IF NOT EXISTS destination_art_started ON destination_art_slots(started);
CREATE TABLE IF NOT EXISTS destination_art (
  place_hash BLOB NOT NULL PRIMARY KEY,
  reserved_day TEXT NOT NULL,
  image BLOB CHECK (image IS NULL OR (typeof(image) = 'blob' AND length(image) BETWEEN 4 AND 1000000))
);
CREATE INDEX IF NOT EXISTS destination_art_day ON destination_art(reserved_day);
