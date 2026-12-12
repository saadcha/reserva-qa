CREATE TABLE provider_availability (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  provider_id BIGINT NOT NULL REFERENCES app_user(id),
  iso_day INTEGER NOT NULL CHECK (iso_day BETWEEN 1 AND 7),
  starts TIME NOT NULL,
  ends TIME NOT NULL,
  CHECK (starts < ends),
  UNIQUE (provider_id, iso_day, starts, ends)
);
CREATE TABLE provider_leave (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  provider_id BIGINT NOT NULL REFERENCES app_user(id),
  starts_at TIMESTAMPTZ NOT NULL,
  ends_at TIMESTAMPTZ NOT NULL,
  CHECK (starts_at < ends_at)
);
CREATE TABLE demo_seed_state (seed_key VARCHAR(100) PRIMARY KEY);
CREATE INDEX provider_leave_range_idx ON provider_leave(provider_id, starts_at, ends_at);
